const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const MALLORY_UID = "mallory_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 2000) => new Date(Date.now() - offsetMs);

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

// 1. Unauthenticated access denial across collections
test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("directory").where("searchable", "==", true).get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(db.collection("channels").where("visibility", "==", "public").get());
  await assertFails(db.collection("status_updates").where("visibility", "==", "public").get());
  await assertFails(db.collection("reports").where("reporterId", "==", ALICE_UID).get());
});

// 2. Private UserProfile PII isolation + Ghost field rejection
test("UserProfile enforces owner isolation, partial updates, and rejects ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_dev",
      displayName: "Alice",
      email: "alice@example.com",
      showLastSeen: true,
      readReceiptsEnabled: true,
      profilePhotoPrivacy: "everyone",
      onlineStatus: "online",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read or modify Alice's private PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Alice can partially update mutable fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Encrypted messaging advocate",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// 3. Public Directory Discovery (Query Alignment)
test("Directory supports filtered searchable queries and blocks unfiltered scraping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_dev",
      displayName: "Alice",
      onlineStatus: "online",
      searchable: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("directory").where("searchable", "==", true).get()
  );
  await assertFails(bobDb.collection("directory").get());
  await assertFails(
    bobDb.collection("directory").doc(ALICE_UID).update({
      displayName: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
});

// 4. Conversations & Messages (Membership, Action-based Updates, Cross-User Denial)
test("Conversations and Messages enforce membership isolation and action-based updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const malloryDb = testEnv.authenticatedContext(MALLORY_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Alice & Bob",
      kind: "direct",
      folder: "personal",
      creatorId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      peerUserId: BOB_UID,
      encrypted: true,
      archived: false,
      pinned: false,
      muted: false,
      locked: false,
      disappearingSeconds: 0,
      slowModeSeconds: 0,
      lastMessagePreview: "Started encrypted chat",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered member queries succeed for Alice & Bob; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(malloryDb.collection("conversations").doc("conv_1").get());
  await assertFails(malloryDb.collection("conversations").get());

  // Alice sends an encrypted message
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        conversationId: "conv_1",
        memberUids: [ALICE_UID, BOB_UID],
        senderId: ALICE_UID,
        senderName: "Alice",
        body: "[Encrypted message]",
        ciphertextB64: "YWJjZGVm",
        ivB64: "MTIzNDU2Nzg5MDEy",
        encrypted: true,
        messageType: "text",
        reactions: [],
        starredByUids: [],
        readByUids: [ALICE_UID],
        edited: false,
        deletedForEveryone: false,
        silent: false,
        viewOnce: false,
        viewOnceOpened: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Bob can query messages with memberUids filter and react/mark read, but CANNOT edit Alice's body
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .update({
        reactions: [`${BOB_UID}:🔥`],
        readByUids: [ALICE_UID, BOB_UID],
        updatedAt: pastDate(1000),
      })
  );
  await assertFails(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .update({
        body: "Forged body",
        updatedAt: pastDate(1000),
      })
  );
  // Alice sends a voice message with audio data URI & waveform stored in Firestore
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_voice_1")
      .set({
        conversationId: "conv_1",
        memberUids: [ALICE_UID, BOB_UID],
        senderId: ALICE_UID,
        senderName: "Alice",
        body: "Voice message (4s)",
        encrypted: false,
        messageType: "voice",
        attachmentLabel: "Voice Note",
        attachmentUri: "data:audio/mp4;base64,AAAAIGZ0eXBpc29t",
        voiceDurationSec: 4,
        voiceWaveform: "15,42,80,65,30,90,50,20",
        reactions: [],
        starredByUids: [],
        readByUids: [ALICE_UID],
        edited: false,
        deletedForEveryone: false,
        silent: false,
        viewOnce: false,
        viewOnceOpened: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  // Bob reacts to Alice's voice message
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_voice_1")
      .update({
        reactions: [`${BOB_UID}:❤️`],
        updatedAt: pastDate(900),
      })
  );
  // Mallory cannot read or write messages
  await assertFails(
    malloryDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .get()
  );

  // Typing indicators: Alice can broadcast her own typing status and Bob can observe it
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc("conv_1")
      .collection("typing")
      .doc(ALICE_UID)
      .set({
        conversationId: "conv_1",
        userId: ALICE_UID,
        displayName: "Alice",
        memberUids: [ALICE_UID, BOB_UID],
        typing: true,
        updatedAt: pastDate(1000),
      })
  );
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("typing")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  // Bob cannot spoof Alice's typing document
  await assertFails(
    bobDb
      .collection("conversations")
      .doc("conv_1")
      .collection("typing")
      .doc(ALICE_UID)
      .set({
        conversationId: "conv_1",
        userId: ALICE_UID,
        displayName: "Alice",
        memberUids: [ALICE_UID, BOB_UID],
        typing: false,
        updatedAt: pastDate(500),
      })
  );
  // Mallory cannot read or write typing indicators
  await assertFails(
    malloryDb
      .collection("conversations")
      .doc("conv_1")
      .collection("typing")
      .doc(ALICE_UID)
      .get()
  );
});

// 5. Channels, Posts, Status Updates, Calls, Blocked, Reports
test("Channels, Posts, Statuses, Calls, Blocked Users, and Reports enforce zero-trust rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  // Channel + Post
  await assertSucceeds(
    aliceDb.collection("channels").doc("chan_1").set({
      name: "ConnectSphere News",
      description: "Official updates",
      category: "channel",
      visibility: "public",
      ownerId: ALICE_UID,
      subscriberUids: [ALICE_UID],
      subscriberCount: 1,
      lastAnnouncement: "Welcome!",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("channels").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    bobDb.collection("channels").doc("chan_1").update({
      subscriberUids: [ALICE_UID, BOB_UID],
      subscriberCount: 2,
      updatedAt: pastDate(1000),
    })
  );
  // Owner publishes post; non-owner cannot publish post
  await assertSucceeds(
    aliceDb.collection("channels").doc("chan_1").collection("posts").doc("post_1").set({
      channelId: "chan_1",
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Release 1.0 is live!",
      visibility: "public",
      viewsCount: 1,
      reactions: [],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("channels").doc("chan_1").collection("posts").doc("post_2").set({
      channelId: "chan_1",
      authorId: BOB_UID,
      authorName: "Bob",
      content: "Unauthorized broadcast",
      visibility: "public",
      viewsCount: 1,
      reactions: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Status update
  await assertSucceeds(
    aliceDb.collection("status_updates").doc("st_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      text: "Hello ConnectSphere!",
      backgroundStyle: "aurora",
      visibility: "public",
      viewerUids: [ALICE_UID],
      reactions: [],
      expiresAtEpochMs: Date.now() + 86400000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("status_updates").where("visibility", "==", "public").get()
  );

  // Calls subcollection (owner-only + terminal state lock on ended)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      userId: ALICE_UID,
      peerUserId: BOB_UID,
      peerName: "Bob",
      callType: "video",
      direction: "outgoing",
      status: "ringing",
      durationSeconds: 0,
      encrypted: true,
      lowDataMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").update({
      status: "ended",
      durationSeconds: 42,
      updatedAt: pastDate(1000),
    })
  );
  // Terminal state lock: once ended, cannot be mutated again
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").update({
      durationSeconds: 99,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("calls").get()
  );

  // Blocked users subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked").doc(MALLORY_UID).set({
      blockedUserId: MALLORY_UID,
      blockedDisplayName: "Mallory",
      blockedUsername: "mallory_spam",
      createdAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blocked").get()
  );

  // UGC Abuse Report (immutable after creation)
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "user",
      targetId: MALLORY_UID,
      reason: "Spam links",
      details: "Sent phishing URL",
      status: "submitted",
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({ reason: "Edited" })
  );
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
});
