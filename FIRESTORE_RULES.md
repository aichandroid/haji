# Aturan Keamanan Cloud Firestore (Haji 2027)

Salin seluruh teks di dalam kotak kode di bawah ini, lalu tempelkan ke tab **Rules** pada **Firestore Database** di Firebase Console.

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Fungsi pembantu otentikasi
    function isAuthenticated() {
      return request.auth != null;
    }

    function isOwner(userId) {
      return isAuthenticated() && request.auth.uid == userId;
    }

    // Memeriksa apakah pemanggil memiliki relasi pelacakan aktif terhadap target
    function hasActiveTrackingConsent(targetUserId) {
      let relId = "rel_" + targetUserId + "_" + request.auth.uid;
      return isAuthenticated() &&
        exists(/databases/$(database)/documents/tracking_relations/$(relId)) &&
        get(/databases/$(database)/documents/tracking_relations/$(relId)).data.status == "ACTIVE";
    }

    function isValidClaimedTokenForRelation() {
      let tokenPath = /databases/$(database)/documents/pairing_tokens/$(request.resource.data.token_id);
      return request.resource.data.token_id is string &&
        exists(tokenPath) &&
        get(tokenPath).data.target_uid == request.resource.data.target_uid &&
        get(tokenPath).data.claimed_by == request.auth.uid;
    }

    // 1. Dokumen User
    match /users/{userId} {
      allow read, write: if isOwner(userId);
    }

    // 2. Token Pairing QR: Terikat pada target_uid pembuat & hanya dapat diklaim satu kali oleh pelacak terautentikasi
    match /pairing_tokens/{tokenId} {
      allow get: if isAuthenticated();
      allow list: if isAuthenticated() && resource.data.target_uid == request.auth.uid;
      allow create: if isAuthenticated() &&
        request.resource.data.target_uid == request.auth.uid &&
        request.resource.data.status == "PENDING";
      allow update: if isAuthenticated() &&
        resource.data.status == "PENDING" &&
        request.resource.data.status == "CLAIMED" &&
        request.resource.data.claimed_by == request.auth.uid &&
        request.resource.data.target_uid == resource.data.target_uid &&
        request.resource.data.diff(resource.data).affectedKeys().hasOnly(['status', 'claimed_by', 'claimed_at']);
      allow delete: if isAuthenticated() && resource.data.target_uid == request.auth.uid;
    }

    // 3. Relasi Tracking: Pembuatan/aktivasi mewajibkan pairing_token sah yang sudah diklaim oleh pemanggil
    match /tracking_relations/{relationId} {
      allow read: if isAuthenticated() &&
        (resource.data.target_uid == request.auth.uid || resource.data.tracker_uid == request.auth.uid);
      allow create: if isAuthenticated() &&
        relationId == "rel_" + request.resource.data.target_uid + "_" + request.auth.uid &&
        request.resource.data.tracker_uid == request.auth.uid &&
        request.resource.data.target_uid != request.auth.uid &&
        request.resource.data.status == "ACTIVE" &&
        isValidClaimedTokenForRelation();
      allow update: if isAuthenticated() && (
        (
          resource.data.target_uid == request.auth.uid &&
          request.resource.data.status == "REVOKED" &&
          request.resource.data.target_uid == resource.data.target_uid &&
          request.resource.data.tracker_uid == resource.data.tracker_uid
        ) || (
          resource.data.tracker_uid == request.auth.uid &&
          relationId == "rel_" + request.resource.data.target_uid + "_" + request.auth.uid &&
          request.resource.data.status == "ACTIVE" &&
          isValidClaimedTokenForRelation()
        )
      );
      allow delete: if isAuthenticated() &&
        (resource.data.target_uid == request.auth.uid || resource.data.tracker_uid == request.auth.uid);
    }

    // 4. Data Lokasi: Hanya pemilik yang menulis; hanya pemilik atau pelacak berizin aktif yang boleh membaca
    match /locations/{userId} {
      allow write: if isOwner(userId);
      allow read: if isOwner(userId) || hasActiveTrackingConsent(userId);
    }

    // 5. Permintaan Lokasi On-Demand
    match /location_requests/{userId} {
      allow read: if isOwner(userId);
      allow write: if isOwner(userId) || hasActiveTrackingConsent(userId);
    }
  }
}
```

---

### Langkah Penerapan di Firebase Console

1. Buka [Firebase Console](https://console.firebase.google.com/) pada proyek **haji-c19a0**.
2. Masuk ke menu **Firestore Database** > tab **Rules**.
3. Kosongkan editor aturan yang ada.
4. Tempelkan teks aturan di atas mulai dari baris `rules_version = '2';` sampai tanda kurung kurawal penutup `}` paling akhir.
5. Klik tombol **Publish** di pojok kanan atas.
