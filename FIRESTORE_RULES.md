# Aturan Keamanan Cloud Firestore (Haji 2027)

Salin seluruh teks di dalam kotak kode di bawah ini, lalu tempelkan ke tab **Rules** pada **Firestore Database** di Firebase Console.

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    function isAuthenticated() {
      return request.auth != null;
    }
    
    function isOwner(userId) {
      return isAuthenticated() && request.auth.uid == userId;
    }

    match /users/{userId} {
      allow read, write: if isOwner(userId);
    }

    match /pairing_tokens/{tokenId} {
      allow read: if isAuthenticated();
      allow create: if isAuthenticated() && request.resource.data.target_uid == request.auth.uid;
      allow update: if isAuthenticated();
      allow delete: if isAuthenticated() && resource.data.target_uid == request.auth.uid;
    }

    match /tracking_relations/{relationId} {
      allow read, update, delete: if isAuthenticated() && 
        (resource.data.target_uid == request.auth.uid || resource.data.tracker_uid == request.auth.uid);
      allow create: if isAuthenticated() && request.resource.data.tracker_uid == request.auth.uid;
    }

    match /locations/{userId} {
      allow write: if isOwner(userId);
      allow read: if isAuthenticated();
    }

    match /location_requests/{userId} {
      allow read, write: if isAuthenticated();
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
