# Upload Tracker — Full & Final Android App (v1.0)

Offline Native Android App (Kotlin + Jetpack Compose + Room DB + Exact AlarmManager) jo aapke sabhi YouTube channels aur Facebook pages ke daily uploads aur customizable reminders (`60m`, `30m`, `10m` before) ko automate karta hai.

## Complete Features Included
- **One-Time Auto-Schedule Rules**: Har channel/page ka Upload Time, Repeat Days (`Daily` ya specific days), aur Custom Reminders (`60,30,10` min before) ek baar set karein.
- **Auto Daily Queue & Missed Tracker**: Roz raat 12:05 AM (aur app khulte hi) aaj ke sabhi uploads aur reminders apne aap ban jate hain. Pichhle din ka chhoota upload alag `Missed` section me dikhta hai.
- **Exact Notifications + Action Buttons**: Upload time se 60m, 30m, 10m (ya custom minutes) pehle exact notification aata hai — sidhe notification se **Mark Uploaded** ya **Snooze 10m** tap kar sakte hain. Upload mark hote hi bache reminders auto-cancel ho jate hain.
- **Video Vault (1-Tap Copy)**: Har video ka Title, Description, Tags/Hashtags aur Upload Link save karein aur 1 tap me copy karke YouTube Studio / Facebook me paste karein.
- **History & Search + Channel Gap Alert**: Purani sabhi videos search karein aur kisi channel par 3+ din se upload na hone par dashboard par alert dekhein.
- **JSON Backup & Restore**: Phone change karne ya data safe rakhne ke liye offline JSON export/import.

## Phone se Direct Final APK Build Kaise Karein (GitHub Actions)
1. GitHub par ek naya repository banayein (e.g. `UploadTrackerApp`).
2. `UploadTrackerApp-Final.zip` ko extract karke saari files (including `.github/workflows/build-apk.yml`) repository me upload/push karein.
3. GitHub repo ke **Actions** tab me jayein → **Build Final UploadTracker APK** automatically start ho jayega (ya **Run workflow** dabayein).
4. Build complete hone par **Artifacts** me `UploadTracker-Final-APK` download karein, extract karein, aur `UploadTracker-Final.apk` apne phone me install kar lein.
