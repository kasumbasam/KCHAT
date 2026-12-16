const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated user cannot read or write any KCHAT collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("profiles").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("groups").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("stories").where("visibleToUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("channels").where("publicChannel", "==", true).get());
});

test("UserAccount PII and preferences are strictly owner-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      about: "Current mood · Available",
      phoneNumber: "+256700000001",
      theme: "dark",
      font: "caveat",
      dndMode: false,
      storyExpiryHours: 24,
      privacyLastSeen: "everyone",
      privacyOnline: "everyone",
      privacyPhoto: "everyone",
      privacyAbout: "everyone",
      readReceipts: true,
      deliveryReceipts: true,
      antiRevoke: false,
      defaultDisappearingSeconds: 0,
      customLists: ["Uni Squad"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or update Alice's private UserAccount
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ username: "Hijacked", updatedAt: nowPast() }));

  // Alice can partially update preferences while keeping createdAt & userId immutable
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      theme: "light",
      font: "pacifico",
      updatedAt: nowPast(),
    })
  );

  // Reject ghost field or tampered future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      theme: "dark",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("PublicProfile allows signed-in lookup without PII and restricts writes to owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      usernameLower: "alice",
      about: "Available",
      onlineStatus: true,
      lastSeenLabel: "Online",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bob.collection("profiles").doc(ALICE_UID).get());
  await assertSucceeds(bob.collection("profiles").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("profiles").doc(ALICE_UID).update({ username: "Bob", updatedAt: nowPast() }));
});

test("PrivateChats and Messages enforce participantUids isolation and filtered list queries", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = nowPast();
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    alice.collection("chats").doc(chatId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      lastMessageText: "Hello Bob!",
      lastMessageType: "text",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageStatus: "sent",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Hello Bob!",
      messageType: "text",
      status: "sent",
      pinned: false,
      starred: false,
      edited: false,
      revoked: false,
      hiddenBy: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered participant queries succeed for Alice and Bob
  await assertSucceeds(alice.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(
    bob.collection("chats").doc(chatId).collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Bob can mark message as read
  await assertSucceeds(
    bob.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      status: "read",
      updatedAt: nowPast(),
    })
  );

  // Bob cannot edit Alice's message text
  await assertFails(
    bob.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      text: "Tampered",
      updatedAt: nowPast(),
    })
  );

  // Charlie cannot read chat or messages, and unfiltered query fails
  await assertFails(charlie.collection("chats").doc(chatId).get());
  await assertFails(charlie.collection("chats").get());
  await assertFails(charlie.collection("chats").doc(chatId).collection("messages").get());
  await assertFails(
    charlie.collection("chats").doc(chatId).collection("messages").where("participantUids", "array-contains", ALICE_UID).get()
  );
});

test("Groups, Calls, Stories, Channels, and AI subcollections enforce zero-trust rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = nowPast();

  // Group
  await assertSucceeds(
    alice.collection("groups").doc("grp_1").set({
      name: "Uni Squad",
      creatorId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Alice", "Bob"],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bob.collection("groups").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(charlie.collection("groups").doc("grp_1").get());

  // Call
  await assertSucceeds(
    alice.collection("calls").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "audio",
      status: "ringing",
      durationSeconds: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("calls").doc("call_1").update({
      status: "connected",
      updatedAt: nowPast(),
    })
  );
  await assertFails(charlie.collection("calls").doc("call_1").get());

  // Story
  await assertSucceeds(
    alice.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      storyType: "text",
      text: "Hello KCHAT!",
      backgroundColor: 0xFF063B46,
      fontStyle: "sans",
      textAlign: "center",
      bold: false,
      italic: false,
      audience: "all_contacts",
      visibleToUids: [ALICE_UID, BOB_UID],
      allowSharing: true,
      likedBy: [],
      viewedBy: [],
      replyCount: 0,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bob.collection("stories").where("visibleToUids", "array-contains", BOB_UID).get());
  await assertFails(charlie.collection("stories").doc("story_1").get());

  // Channel
  await assertSucceeds(
    alice.collection("channels").doc("chan_1").set({
      name: "Campus Updates",
      description: "News",
      creatorId: ALICE_UID,
      creatorName: "Alice",
      publicChannel: true,
      followerUids: [ALICE_UID],
      followerCount: 1,
      lastUpdateText: "Welcome!",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bob.collection("channels").where("publicChannel", "==", true).get());
  await assertFails(bob.collection("channels").doc("chan_1").update({ name: "Hijack", updatedAt: nowPast() }));

  // AI conversations & memories (strictly owner-only)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("conv_1").set({
      ownerId: ALICE_UID,
      title: "Study help",
      chatScope: "assistant",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("ai_conversations").get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("ai_memories").doc("mem_1").set({
      ownerId: ALICE_UID,
      memory: "I am a computer science student.",
      createdAt: ts,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("ai_memories").get());
});

test("Phone index enforces get-only lookup, valid SHA-256 keys, and owner-only writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const validHash = "a".repeat(64);
  const ts = nowPast();

  // Owner can register phone hash
  await assertSucceeds(
    alice.collection("phone_index").doc(validHash).set({
      ownerId: ALICE_UID,
      userId: ALICE_UID,
      username: "Alice",
      about: "Available",
      updatedAt: ts,
    })
  );

  // Signed-in peer can get single hash doc, but list is blocked to prevent scraping
  await assertSucceeds(bob.collection("phone_index").doc(validHash).get());
  await assertFails(bob.collection("phone_index").get());
  await assertFails(unauth.collection("phone_index").doc(validHash).get());

  // Spoofed ownerId or invalid hash format rejected
  await assertFails(
    bob.collection("phone_index").doc("b".repeat(64)).set({
      ownerId: ALICE_UID,
      userId: ALICE_UID,
      username: "Spoof",
      about: "",
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("phone_index").doc("not_a_sha256").set({
      ownerId: ALICE_UID,
      userId: ALICE_UID,
      username: "Alice",
      about: "",
      updatedAt: ts,
    })
  );
  // Peer cannot overwrite or delete Alice's entry
  await assertFails(bob.collection("phone_index").doc(validHash).delete());
  await assertSucceeds(alice.collection("phone_index").doc(validHash).delete());
});

test("UserAccount sans font and ChatGroup description are accepted", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      about: "Available",
      theme: "dark",
      font: "sans",
      dndMode: false,
      storyExpiryHours: 24,
      privacyLastSeen: "everyone",
      privacyOnline: "everyone",
      privacyPhoto: "everyone",
      privacyAbout: "everyone",
      readReceipts: true,
      deliveryReceipts: true,
      antiRevoke: false,
      defaultDisappearingSeconds: 0,
      customLists: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("groups").doc("grp_desc").set({
      name: "Family Group",
      description: "Family first",
      creatorId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Alice", "Bob"],
      lastMessageText: "",
      lastMessageSenderName: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("groups").doc("grp_desc").update({
      description: "Updated family description",
      updatedAt: nowPast(),
    })
  );
});

test("Story viewerTimestamps, like updates, and PublicProfile readReceipts follow rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      usernameLower: "alice",
      about: "Available",
      onlineStatus: true,
      lastSeenLabel: "Online",
      readReceipts: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).update({
      readReceipts: false,
      updatedAt: nowPast(),
    })
  );

  await assertSucceeds(
    alice.collection("stories").doc("story_views_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      storyType: "text",
      text: "Check my views!",
      backgroundColor: 0xFF063B46,
      fontStyle: "sans",
      textAlign: "center",
      bold: false,
      italic: false,
      audience: "all_contacts",
      visibleToUids: [ALICE_UID, BOB_UID],
      allowSharing: true,
      likedBy: [],
      viewedBy: [],
      viewerTimestamps: {},
      replyCount: 0,
      expiresAtMillis: Date.now() + 21600000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Visible viewer Bob records first-view timestamp and like
  await assertSucceeds(
    bob.collection("stories").doc("story_views_1").update({
      viewedBy: [BOB_UID],
      viewerTimestamps: { [BOB_UID]: Date.now() },
      likedBy: [BOB_UID],
      updatedAt: nowPast(),
    })
  );

  // Charlie (not in visibleToUids) cannot update views
  await assertFails(
    charlie.collection("stories").doc("story_views_1").update({
      viewedBy: [BOB_UID, CHARLIE_UID],
      updatedAt: nowPast(),
    })
  );
});


