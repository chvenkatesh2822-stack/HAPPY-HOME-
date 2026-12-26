# HAPPY HOME — Responsive Web App

This standalone responsive Web App (`HTML / CSS / JS` + Firebase v10 modular SDK) connects directly to the **exact same Firebase Authentication & named Firestore database** as the HAPPY HOME Android app.

## 1. One-Time Setup
1. Open **Firebase Console** -> Project `gen-lang-client-0350207831` -> **Project Settings** -> **Your apps** -> add a **Web App** if not yet created.
2. Copy the `appId` into `web/firebase-config.js` (the `projectId`, `authDomain`, `storageBucket`, `messagingSenderId`, `apiKey`, and named `FIRESTORE_DATABASE_ID` are already pre-filled).
3. In **Firebase Console -> Authentication -> Settings -> Authorized domains**, add your hosting domain (e.g., `gen-lang-client-0350207831.web.app`, your `.netlify.app`, `.vercel.app`, or `.github.io` domain) so Google Sign-In (`select_account`) works smoothly.

## 2. Free Hosting Options

### Option A — Firebase Hosting (Recommended)
From the project root:
```bash
firebase deploy --only hosting
```
`firebase.json` is already configured to serve `/web` with SPA rewrites and security headers.

### Option B — Netlify Drop (Zero CLI)
Drag and drop the `web/` folder onto https://app.netlify.com/drop — live HTTPS URL in seconds.

### Option C — Vercel or GitHub Pages
Upload/point the static root directory to `web/`. No build step or `npm install` is required.

## 3. Security Notes
- Admin privileges require a **Google-verified** email matching `chvenkatesh2822@gmail.com` (enforced server-side by `firestore.rules`).
- All non-Admin accounts open in the Read-Only Technician Hub with community suggestions, Marketplace contact lock, Video Likes/Comments, and Creator Credits.
- `spareParts` and `marketplaceListings` never store wholesale Buy/Sell prices or seller phone numbers.
