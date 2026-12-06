# AI Mitra

Hinglish AI assistant (Gemini) jo chat, coding help, text likhna/edit karna aur phone screen control (tap, scroll, type) kar sakta hai. Har action se pehle aapse confirm leta hai.

## APK banane ke steps (free)
1. GitHub par naya repo banao (jaise `AIMitra`).
2. Is zip ka saara content repo me upload karo (`.github` folder bhi, warna APK nahi banega).
3. Repo ke **Actions** tab me **Build APK** workflow chalao (Run workflow). 5-8 min lagte hain.
4. Run khatam hone par neeche **Artifacts** se `AIMitra-debug-apk` download karo, zip kholo, `app-debug.apk` install karo.

## Pehli baar setup
1. App kholo, Settings (⚙) me free Gemini API key daalo: https://aistudio.google.com/apikey
2. Phone control ke liye: Settings > Accessibility > Installed apps > AI Mitra > ON.
   Android 13+ par agar option grey ho: Settings > Apps > AI Mitra > ⋮ (teen dots) > **Allow restricted settings**, phir Accessibility ON karo.

## Kya bol sakte ho
- "Ek Python function likho jo prime check kare"
- "Is message ko polite banao: ..."
- "YouTube kholo aur lofi search karo"
- "Rahul ko SMS likho ki main 10 min me aa raha hoon" (SMS screen khulti hai, Send aap dabate ho)

## Limits
- Password/OTP/payment jaisi cheezein AI ko khud karne ke liye na kahein.
- Model name Settings me badal sakte ho agar Google purana model band kar de.
