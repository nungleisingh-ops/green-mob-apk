const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const CHARLIE_UID = "charlie_uid_303";
const ALICE_SEC_ID = "GM-A1B2C3D4E5";
const BOB_SEC_ID = "GM-B2C3D4E5F6";
const ALICE_REF_CODE = "GMALICE1";
const BOB_REF_CODE = "GMBOB222";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function futureTime(msOffset = 60000) {
  return new Date(Date.now() + msOffset);
}

function buildInitialWallet(uid, secId = ALICE_SEC_ID, refCode = ALICE_REF_CODE, name = "Alice Green") {
  const now = pastTime(5000);
  return {
    userId: uid,
    uniqueSecurityId: secId,
    referralCode: refCode,
    referredByCode: "",
    referredByUid: "",
    referralCount: 0,
    referralBonusExpiresAtMs: 0,
    displayName: name,
    email: `${uid}@example.com`,
    coinBalance: 0.0,
    totalEarnedCoins: 0.0,
    streakDay: 0,
    lastCheckInDate: "",
    videosWatchedToday: 0,
    lastVideoDate: "",
    totalSpins: 0,
    totalVideosWatched: 0,
    totalTasksDone: 0,
    totalWithdrawalsDone: 0,
    preferredGoal: "RECHARGE",
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated user cannot read or write wallets, earnings, referrals, or withdrawals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildInitialWallet(ALICE_UID)));
  await assertFails(unauthDb.collection("referralCodes").doc(ALICE_REF_CODE).get());
  await assertFails(unauthDb.collection("withdrawal_requests").doc("SR-000001").get());
});

test("Owner can earn coins, redeem friend referrals for +1 day 1.5x boost per friend, and submit serial-ordered withdrawals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const aliceDoc = aliceDb.collection("users").doc(ALICE_UID);
  const bobDoc = bobDb.collection("users").doc(BOB_UID);

  await assertSucceeds(aliceDoc.set(buildInitialWallet(ALICE_UID, ALICE_SEC_ID, ALICE_REF_CODE, "Alice Green")));
  await assertSucceeds(
    aliceDb.collection("referralCodes").doc(ALICE_REF_CODE).set({
      ownerUid: ALICE_UID,
      code: ALICE_REF_CODE,
      ownerName: "Alice Green",
      createdAt: pastTime(4000),
    })
  );

  await assertSucceeds(bobDoc.set(buildInitialWallet(BOB_UID, BOB_SEC_ID, BOB_REF_CODE, "Bob Green")));

  // Bob looks up Alice's referral code and claims it atomically
  await assertSucceeds(bobDb.collection("referralCodes").doc(ALICE_REF_CODE).get());
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      tx.set(bobDb.collection("referralClaims").doc(BOB_UID), {
        claimerUid: BOB_UID,
        referrerUid: ALICE_UID,
        codeUsed: ALICE_REF_CODE,
        createdAt: pastTime(1500),
      });
      tx.set(bobDb.collection("users").doc(ALICE_UID).collection("referrals").doc(BOB_UID), {
        claimerUid: BOB_UID,
        claimerName: "Bob Green",
        referrerUid: ALICE_UID,
        codeUsed: ALICE_REF_CODE,
        multiplier: 1.5,
        bonusHours: 24,
        bonusApplied: false,
        createdAt: pastTime(1500),
      });
      tx.update(bobDoc, {
        referredByCode: ALICE_REF_CODE,
        referredByUid: ALICE_UID,
        updatedAt: pastTime(1500),
      });
    })
  );

  // Alice applies Bob's referral -> +1 day (24h) of 1.5x boost
  const oneDayMs = 24 * 60 * 60 * 1000;
  const aliceExpiry1 = Date.now() + oneDayMs;
  await assertSucceeds(
    aliceDoc.collection("referrals").doc(BOB_UID).update({
      bonusApplied: true,
      appliedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDoc.update({
      referralCount: 1,
      referralBonusExpiresAtMs: aliceExpiry1,
      updatedAt: pastTime(1000),
    })
  );

  // Charlie also claims Alice's code -> Alice gets +1 more day (2 days total proportional to 2 friends)
  await assertSucceeds(
    charlieDb.collection("users").doc(CHARLIE_UID).set(
      buildInitialWallet(CHARLIE_UID, "GM-C3D4E5F6A7", "GMCHARL3", "Charlie Green")
    )
  );
  await assertSucceeds(
    charlieDb.collection("users").doc(ALICE_UID).collection("referrals").doc(CHARLIE_UID).set({
      claimerUid: CHARLIE_UID,
      claimerName: "Charlie Green",
      referrerUid: ALICE_UID,
      codeUsed: ALICE_REF_CODE,
      multiplier: 1.5,
      bonusHours: 24,
      bonusApplied: false,
      createdAt: pastTime(900),
    })
  );
  await assertSucceeds(
    aliceDoc.collection("referrals").doc(CHARLIE_UID).update({
      bonusApplied: true,
      appliedAt: pastTime(800),
    })
  );
  await assertSucceeds(
    aliceDoc.update({
      referralCount: 2,
      referralBonusExpiresAtMs: aliceExpiry1 + oneDayMs,
      updatedAt: pastTime(800),
    })
  );

  // Seed coins for Alice and submit serial-wise withdrawals SR-000001 and SR-000002
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      coinBalance: 15000.0,
    });
  });

  await assertSucceeds(
    aliceDb.collection("system").doc("withdrawalCounter").set({
      lastSerial: 1,
      updatedAt: pastTime(600),
    })
  );
  await assertSucceeds(
    aliceDoc.update({
      coinBalance: 12856.0,
      totalWithdrawalsDone: 1,
      updatedAt: pastTime(600),
    })
  );
  await assertSucceeds(
    aliceDoc.collection("withdrawals").doc("wd_gift").set({
      serialNumber: 1,
      serialId: "SR-000001",
      userId: ALICE_UID,
      userSecurityId: ALICE_SEC_ID,
      method: "GIFT_CARD",
      amountRs: 100.0,
      coinsDeducted: 2144.0,
      destination: "alice@example.com",
      providerDetail: "Amazon Pay • Rs 100 Gift Card",
      status: "PENDING",
      createdAt: pastTime(600),
      updatedAt: pastTime(600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdrawal_requests").doc("SR-000001").set({
      serialNumber: 1,
      serialId: "SR-000001",
      userId: ALICE_UID,
      userSecurityId: ALICE_SEC_ID,
      userName: "Alice Green",
      userEmail: `${ALICE_UID}@example.com`,
      method: "GIFT_CARD",
      packTitle: "Rs 100 Gift Card",
      amountRs: 100.0,
      coinsDeducted: 2144.0,
      destination: "alice@example.com",
      providerDetail: "Amazon Pay • Rs 100 Gift Card",
      status: "PENDING",
      createdAt: pastTime(600),
      updatedAt: pastTime(600),
    })
  );

  // Second serial withdrawal SR-000002 by Bob
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).update({
      coinBalance: 5000.0,
    });
  });
  await assertSucceeds(
    bobDb.collection("system").doc("withdrawalCounter").update({
      lastSerial: 2,
      updatedAt: pastTime(400),
    })
  );
  await assertSucceeds(
    bobDb.collection("withdrawal_requests").doc("SR-000002").set({
      serialNumber: 2,
      serialId: "SR-000002",
      userId: BOB_UID,
      userSecurityId: BOB_SEC_ID,
      userName: "Bob Green",
      userEmail: `${BOB_UID}@example.com`,
      method: "MLBB_DIAMONDS",
      packTitle: "5 Diamonds",
      amountRs: 15.0,
      coinsDeducted: 322.0,
      destination: "123456789",
      secondaryInfo: "2045",
      providerDetail: "MLBB • 5 Diamonds",
      status: "PENDING",
      createdAt: pastTime(400),
      updatedAt: pastTime(400),
    })
  );
});

test("Security bounds reject self-referrals, referral code scraping, serial skipping, and cross-user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDoc = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(aliceDoc.set(buildInitialWallet(ALICE_UID)));

  // Reject listing referralCodes or withdrawal_requests
  await assertFails(bobDb.collection("referralCodes").get());
  await assertFails(bobDb.collection("withdrawal_requests").get());

  // Reject self-referral claim
  await assertFails(
    aliceDb.collection("referralClaims").doc(ALICE_UID).set({
      claimerUid: ALICE_UID,
      referrerUid: ALICE_UID,
      codeUsed: ALICE_REF_CODE,
      createdAt: pastTime(500),
    })
  );

  // Reject skipping serial counter from non-existent directly to 5
  await assertFails(
    aliceDb.collection("system").doc("withdrawalCounter").set({
      lastSerial: 5,
      updatedAt: pastTime(500),
    })
  );

  // Reject changing uniqueSecurityId or referralCode
  await assertFails(
    aliceDoc.update({
      uniqueSecurityId: "GM-HACKED9999",
      preferredGoal: "GIFT_CARD",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDoc.update({
      referralCode: "GMHACK99",
      preferredGoal: "GIFT_CARD",
      updatedAt: pastTime(500),
    })
  );

  // Reject >50 videos
  await assertFails(
    aliceDoc.update({
      coinBalance: 255.0,
      totalEarnedCoins: 255.0,
      videosWatchedToday: 51,
      lastVideoDate: "2026-12-14",
      totalVideosWatched: 1,
      totalTasksDone: 1,
      updatedAt: pastTime(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDoc.update({
      preferredGoal: "GIFT_CARD",
      updatedAt: futureTime(),
    })
  );

  // Reject cross-user reads
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("withdrawals").get());
});
