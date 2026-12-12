# Project Rules: YuukinOffice (Windows 11 8GB RAM + GitHub Actions Cloud Build)

1. **Zero Local Compilation (8GB RAM Host):** Host ini adalah laptop Windows 11 dengan RAM 8GB. DILARANG menginstal Android SDK/NDK, C++ compiler, atau menjalankan `make` / `./gradlew` secara lokal. Seluruh kompilasi WAJIB dieksekusi di GitHub Actions (`ubuntu-24.04` / `ubuntu-latest`) dan dikontrol via GitHub CLI (`gh`).
2. **Git Sparse-Checkout Protection:** Untuk mencegah Antigravity kehabisan RAM saat mengindeks kode C++, gunakan `git sparse-checkout` di mesin lokal agar folder C++ raksasa (`engine/` atau `core/`) TIDAK di-checkout di Windows. Hanya checkout `android/`, `browser/`, `.github/`, dan file konfigurasi root. Checkout penuh hanya dilakukan di dalam runner GitHub Actions.
3. **GitHub Runner Disk & Timeout Survival:**
   - Workflow kompilasi C++ WAJIB menjalankan langkah pembersihan disk di awal job (menghapus `/usr/share/dotnet`, `/opt/ghc`, `/usr/local/lib/android` NDK lama, Docker images, CodeQL) agar tersedia >50 GB ruang SSD kosong.
   - Hanya kompilasi target `arm64-v8a` dengan flag `--disable-debug`, `--disable-symbols`, `--disable-lto`, dan tanpa unit test.
   - Gunakan `actions/cache` untuk `ccache` dengan kondisi `if: always()` dan set `timeout-minutes: 330` agar jika build pertama mendekati batas 6 jam GitHub, cache tetap tersimpan dan run kedua langsung tuntas.
4. **Two-Stage Pipeline Architecture:**
   - `1-build-engine.yml` (`workflow_dispatch`): Mengompilasi C++ `engine/`, melakukan `llvm-strip` pada `.so`, lalu mengunggah arsip hasil build ke GitHub Release tag `engine-cache-v1`.
   - `2-build-apk.yml`: Mengunduh `engine-cache-v1` dalam hitungan detik, mem-build bundle JS `browser/` + Gradle `android/`, dan menghasilkan APK dalam <10 menit.
5. **JNI Namespace Protection & Offline Privacy:** Saat rebranding ke `com.yuukin.office` ("YuukinOffice"), HANYA ubah `applicationId` di Gradle, `FileProvider` authorities, dan string/icon UI. JANGAN mengubah nama package Java/Kotlin (`org.libreoffice.*` / `com.collabora.*`) yang terikat ke fungsi native JNI C++. Hapus semua telemetri, upsell cloud, dan blokir akses jaringan eksternal.
6. **Autonomous CI Debugging:** Gunakan `gh workflow run`, `gh run list`, dan `gh run view <id> --log-failed` untuk memantau build dan memperbaiki error kompilasi secara mandiri tanpa meminta user membuka browser.