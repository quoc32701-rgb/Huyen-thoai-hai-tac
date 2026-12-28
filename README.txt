Huyền Thoại Hải Tặc v2.0.0 — source engine 3D native Android
Java + OpenGL ES 3.0, không HTML/WebView. Package com.grace.huyenthoaihactac, versionCode 200.

Cấu trúc:
- native/src/... : engine (Engine/GlRenderer/Models), game logic, data 216 tướng, UI, save, SFX
- native/tests/ : LogicTest + RenderHarness
- project/ : AndroidManifest.xml + res
- native/build_native.sh : script build APK (cần Android SDK build-tools 34 + JDK; đặt KEYSTORE_PASS/KEY_PASS qua biến môi trường, keystore không kèm trong zip)

Build: KEYSTORE_PASS=... KEY_PASS=... ./native/build_native.sh 2.0.0 200 out.apk
Lưu ý: ký bằng keystore khác sẽ không cài đè được bản v2 đã gửi (khác chứng chỉ) — gỡ bản cũ trước, save sẽ mất.
Nhân vật/nội dung gốc, không asset One Piece.
