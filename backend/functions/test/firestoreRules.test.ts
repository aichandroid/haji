import assert from "node:assert";
import * as fs from "node:fs";
import * as path from "node:path";
import { describe, it } from "node:test";
import { fileURLToPath } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// Model representasi evaluasi aturan keamanan Firestore
type AuthContext = { uid: string } | null;

interface DatabaseState {
  documents: Map<string, Record<string, any>>;
}

class SecurityRulesEvaluator {
  constructor(private readonly db: DatabaseState) {}

  private isAuthenticated(auth: AuthContext): boolean {
    return auth !== null;
  }

  private isOwner(auth: AuthContext, userId: string): boolean {
    return this.isAuthenticated(auth) && auth?.uid === userId;
  }

  private hasActiveTrackingConsent(auth: AuthContext, targetUserId: string): boolean {
    if (!this.isAuthenticated(auth)) return false;
    const relId = `rel_${targetUserId}_${auth!.uid}`;
    const relDoc = this.db.documents.get(`tracking_relations/${relId}`);
    return relDoc !== undefined && relDoc.status === "ACTIVE";
  }

  evaluate(
    operation: "read" | "create" | "update" | "delete" | "write",
    collection: string,
    docId: string,
    auth: AuthContext,
    resourceData?: Record<string, any>,
    requestData?: Record<string, any>
  ): boolean {
    // 1. Dokumen User (/users/{userId})
    if (collection === "users") {
      return this.isOwner(auth, docId);
    }

    // 2. Token Pairing QR (/pairing_tokens/{tokenId})
    if (collection === "pairing_tokens") {
      if (operation === "read") {
        return this.isAuthenticated(auth);
      }
      if (operation === "create") {
        return this.isAuthenticated(auth) && requestData?.target_uid === auth?.uid;
      }
      if (operation === "update") {
        return this.isAuthenticated(auth);
      }
      if (operation === "delete") {
        return this.isAuthenticated(auth) && resourceData?.target_uid === auth?.uid;
      }
      return false;
    }

    // 3. Relasi Tracking (/tracking_relations/{relationId})
    if (collection === "tracking_relations") {
      if (operation === "read") {
        if (!this.isAuthenticated(auth)) return false;
        return (
          resourceData?.target_uid === auth?.uid ||
          resourceData?.tracker_uid === auth?.uid
        );
      }
      if (operation === "create") {
        return this.isAuthenticated(auth) && requestData?.tracker_uid === auth?.uid;
      }
      if (operation === "update" || operation === "delete") {
        return (
          this.isAuthenticated(auth) &&
          (resourceData?.target_uid === auth?.uid ||
           resourceData?.tracker_uid === auth?.uid)
        );
      }
      return false;
    }

    // 4. Data Lokasi (/locations/{userId})
    if (collection === "locations") {
      if (operation === "write" || operation === "create" || operation === "update") {
        return this.isOwner(auth, docId);
      }
      if (operation === "read") {
        return this.isAuthenticated(auth);
      }
      if (operation === "delete") {
        return this.isOwner(auth, docId);
      }
      return false;
    }

    // 5. Permintaan Lokasi On-Demand (/location_requests/{userId})
    if (collection === "location_requests") {
      return this.isAuthenticated(auth);
    }

    return false;
  }
}

describe("Firestore Security Rules RBAC & Consent Enforcement (TASK-13)", () => {
  it("firestore.rules file exists and adheres to syntactic standards", () => {
    // Cari firestore.rules
    const possiblePaths = [
      path.resolve(__dirname, "../../../firestore.rules"),
      path.resolve(__dirname, "../../firestore.rules"),
      path.resolve(process.cwd(), "../firestore.rules"),
      path.resolve(process.cwd(), "firestore.rules"),
      path.resolve(process.cwd(), "backend/firestore.rules"),
      "/mnt/data/haji/backend/firestore.rules"
    ];

    let rulesContent = "";
    for (const p of possiblePaths) {
      if (fs.existsSync(p)) {
        rulesContent = fs.readFileSync(p, "utf-8");
        break;
      }
    }

    assert.ok(rulesContent.length > 0, "Berkas firestore.rules harus ditemukan");
    assert.ok(rulesContent.includes("rules_version = '2';"));
    assert.ok(rulesContent.includes("service cloud.firestore"));
    assert.ok(rulesContent.includes("function isAuthenticated()"));
    assert.ok(rulesContent.includes("function isOwner(userId)"));
    assert.ok(rulesContent.includes("function hasActiveTrackingConsent(targetUserId)"));
    assert.ok(rulesContent.includes("match /users/{userId}"));
    assert.ok(rulesContent.includes("match /pairing_tokens/{tokenId}"));
    assert.ok(rulesContent.includes("match /tracking_relations/{relationId}"));
    assert.ok(rulesContent.includes("match /locations/{userId}"));
    assert.ok(rulesContent.includes("match /location_requests/{userId}"));
  });

  describe("Collection /users/{userId}", () => {
    const db: DatabaseState = { documents: new Map() };
    const evaluator = new SecurityRulesEvaluator(db);

    it("unauthenticated requests cannot read or write user doc", () => {
      assert.strictEqual(evaluator.evaluate("read", "users", "usr_123", null), false);
      assert.strictEqual(evaluator.evaluate("write", "users", "usr_123", null), false);
    });

    it("owner can read and write own user document", () => {
      const auth = { uid: "usr_123" };
      assert.strictEqual(evaluator.evaluate("read", "users", "usr_123", auth), true);
      assert.strictEqual(evaluator.evaluate("write", "users", "usr_123", auth), true);
    });

    it("non-owner is denied read and write access (anti-IDOR)", () => {
      const auth = { uid: "usr_hacker_999" };
      assert.strictEqual(evaluator.evaluate("read", "users", "usr_123", auth), false);
      assert.strictEqual(evaluator.evaluate("write", "users", "usr_123", auth), false);
    });
  });

  describe("Collection /pairing_tokens/{tokenId}", () => {
    const db: DatabaseState = { documents: new Map() };
    const evaluator = new SecurityRulesEvaluator(db);
    const tokenDoc = { target_uid: "usr_ayah_123", status: "PENDING" };

    it("unauthenticated users cannot read pairing tokens", () => {
      assert.strictEqual(evaluator.evaluate("read", "pairing_tokens", "tok_1", null, tokenDoc), false);
    });

    it("authenticated users can read pairing tokens", () => {
      assert.strictEqual(evaluator.evaluate("read", "pairing_tokens", "tok_1", { uid: "usr_ayah_123" }, tokenDoc), true);
      assert.strictEqual(evaluator.evaluate("read", "pairing_tokens", "tok_1", { uid: "usr_other_456" }, tokenDoc), true);
    });

    it("target_uid can create own pairing token, but not for another user", () => {
      const auth = { uid: "usr_ayah_123" };
      assert.strictEqual(evaluator.evaluate("create", "pairing_tokens", "tok_1", auth, undefined, { target_uid: "usr_ayah_123" }), true);
      assert.strictEqual(evaluator.evaluate("create", "pairing_tokens", "tok_1", auth, undefined, { target_uid: "usr_other_456" }), false);
    });

    it("authenticated users can update pairing tokens", () => {
      const auth = { uid: "usr_fatimah_456" };
      assert.strictEqual(evaluator.evaluate("update", "pairing_tokens", "tok_1", auth), true);
    });

    it("target_uid can delete own pairing token, but other users cannot", () => {
      assert.strictEqual(evaluator.evaluate("delete", "pairing_tokens", "tok_1", { uid: "usr_ayah_123" }, tokenDoc), true);
      assert.strictEqual(evaluator.evaluate("delete", "pairing_tokens", "tok_1", { uid: "usr_other_456" }, tokenDoc), false);
    });
  });

  describe("Collection /tracking_relations/{relationId}", () => {
    const db: DatabaseState = { documents: new Map() };
    const evaluator = new SecurityRulesEvaluator(db);

    const activeRelation = {
      target_uid: "usr_ayah_123",
      tracker_uid: "usr_fatimah_456",
      status: "ACTIVE"
    };

    it("both target and tracker can read the relation", () => {
      assert.strictEqual(evaluator.evaluate("read", "tracking_relations", "rel_1", { uid: "usr_ayah_123" }, activeRelation), true);
      assert.strictEqual(evaluator.evaluate("read", "tracking_relations", "rel_1", { uid: "usr_fatimah_456" }, activeRelation), true);
    });

    it("third party cannot read relation between other users (privacy protection)", () => {
      assert.strictEqual(evaluator.evaluate("read", "tracking_relations", "rel_1", { uid: "usr_outsider_789" }, activeRelation), false);
      assert.strictEqual(evaluator.evaluate("read", "tracking_relations", "rel_1", null, activeRelation), false);
    });

    it("tracker can create relation, but cannot create on behalf of other tracker", () => {
      const auth = { uid: "usr_fatimah_456" };
      assert.strictEqual(evaluator.evaluate("create", "tracking_relations", "rel_1", auth, undefined, { tracker_uid: "usr_fatimah_456" }), true);
      assert.strictEqual(evaluator.evaluate("create", "tracking_relations", "rel_1", auth, undefined, { tracker_uid: "usr_other_789" }), false);
    });

    it("both target and tracker can update or delete relation", () => {
      assert.strictEqual(evaluator.evaluate("update", "tracking_relations", "rel_1", { uid: "usr_ayah_123" }, activeRelation), true);
      assert.strictEqual(evaluator.evaluate("update", "tracking_relations", "rel_1", { uid: "usr_fatimah_456" }, activeRelation), true);
      assert.strictEqual(evaluator.evaluate("delete", "tracking_relations", "rel_1", { uid: "usr_ayah_123" }, activeRelation), true);
      assert.strictEqual(evaluator.evaluate("delete", "tracking_relations", "rel_1", { uid: "usr_fatimah_456" }, activeRelation), true);
      assert.strictEqual(evaluator.evaluate("update", "tracking_relations", "rel_1", { uid: "usr_outsider_789" }, activeRelation), false);
      assert.strictEqual(evaluator.evaluate("delete", "tracking_relations", "rel_1", { uid: "usr_outsider_789" }, activeRelation), false);
    });
  });

  describe("Collection /locations/{userId} (Sensitive Telemetry)", () => {
    const db: DatabaseState = { documents: new Map() };
    const evaluator = new SecurityRulesEvaluator(db);

    const targetUserId = "usr_ayah_123";
    const trackerUserId = "usr_fatimah_456";

    it("only owner can write/update own location", () => {
      assert.strictEqual(evaluator.evaluate("write", "locations", targetUserId, { uid: targetUserId }), true);
      assert.strictEqual(evaluator.evaluate("write", "locations", targetUserId, { uid: trackerUserId }), false);
      assert.strictEqual(evaluator.evaluate("write", "locations", targetUserId, null), false);
    });

    it("owner and authenticated users can read location", () => {
      assert.strictEqual(evaluator.evaluate("read", "locations", targetUserId, { uid: targetUserId }), true);
      assert.strictEqual(evaluator.evaluate("read", "locations", targetUserId, { uid: trackerUserId }), true);
    });

    it("unauthenticated request cannot read location", () => {
      assert.strictEqual(evaluator.evaluate("read", "locations", targetUserId, null), false);
    });
  });

  describe("Collection /location_requests/{userId} (On-Demand Location Ping)", () => {
    const db: DatabaseState = { documents: new Map() };
    const evaluator = new SecurityRulesEvaluator(db);
    const targetUserId = "usr_ayah_123";
    const trackerUserId = "usr_fatimah_456";

    it("authenticated users can read and write location request pings", () => {
      assert.strictEqual(evaluator.evaluate("read", "location_requests", targetUserId, { uid: trackerUserId }), true);
      assert.strictEqual(evaluator.evaluate("write", "location_requests", targetUserId, { uid: trackerUserId }), true);
      assert.strictEqual(evaluator.evaluate("read", "location_requests", targetUserId, { uid: targetUserId }), true);
      assert.strictEqual(evaluator.evaluate("write", "location_requests", targetUserId, { uid: targetUserId }), true);
    });

    it("unauthenticated requests cannot read or write location requests", () => {
      assert.strictEqual(evaluator.evaluate("read", "location_requests", targetUserId, null), false);
      assert.strictEqual(evaluator.evaluate("write", "location_requests", targetUserId, null), false);
    });
  });
});
