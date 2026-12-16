# Aurova: catatan lanjutan (update 2026-12-16 07:37, setelah Full68)

## Cara kerja
- Repo app: vinxzoffcc/Aurova-Music. Kerja di /home/claude/work/cur3/x. Pembanding (file asli upload): /home/claude/work/cur3/orig.
- Sandbox TIDAK punya Android SDK, jadi kode tidak bisa di-build di sini. User build lewat GitHub Actions: upload 1 zip ke root repo, jalankan "Unzip Website", lalu "Build check", lalu "Build release APK".
- Zip: semua file yang beda dari orig (filecmp shallow=False), skip .git/build/.gradle, ditambah playlist.html di root. Nama berikutnya: Aurova-Full69.zip.
- Cek kurung {} dan () tiap file yang diubah harus 0/0.
- User pakai bahasa Indonesia santai. Balasan singkat dan langsung.
- BATAS UPLOAD: pengiriman file ke user sempat kena 429 (batas jumlah file per akun). Full68 belum terkirim. Jangan coba kirim ulang sebelum batasnya reset. Kalau perlu, isi zip bisa diringkas di chat.

## Status zip
- Terkirim: Full59 s/d Full67.
- Belum terkirim (ada di out6): Aurova-Full68.zip.

## Isi Full68 (belum dibuild/dites)
- Dynamic Island: setiap write pref naik versi di IslandPrefs.version (StateFlow). Halaman pengaturan dan pratinjau pakai itu. Segments (pilihan segmen) pegang pilihan sendiri, jadi sorotan pindah saat di-tap.
- Pratinjau kapsul/kartu: tap untuk buka/tutup, hint "Ketuk kapsul untuk membuka kartu", sampul 64dp, tombol lirik (kiri) dan atur lagu (kanan) di baris kontrol.
- Player layout sheet ("Lagu sekarang" + Die On This Hill): tombol prev/play/next polos (bare) seperti foto Auvalys; tombol Atur lagu (QueueMusic) di kiri, buka menu lagu via menuButton.

## Yang sudah dikerjakan sebelumnya (ringkas)
- Badge kualitas "Opus • 132 kbps" di baris waktu, disimpan permanen di prefs (QualityStore). Muncul setelah lagu di-stream/di-download dengan build ini.
- Judul lagu di header "Lagu sekarang" (Full66: zIndex supaya tidak ketutup cover).
- Halaman playlist (ui/collection/LocalPlaylistScreen.kt) dibuat ulang gaya Auvalys; build error matchParentSize sudah diperbaiki (Full62).
- Menu lagu (Menus.kt song()): Putar setelah ini / Selipkan ke antrean (insertAfterNext = setelah lagu berikutnya) / Tambah di akhir; grup Lagu disukai dan Bagikan.
- Bagikan playlist: link web dengan daftar di fragment (#base64url JSON). Halaman playlist.html di root zip. BASE di data/PlaylistShare.kt = https://aurova-web.vercel.app/playlist (TEBAKAN).
- Stiker gambar: pemotongan 500 karakter dimatikan untuk data WebP (ChatRepo.send, Full61). User sudah konfirmasi stiker bisa tampil.
- Tombol transport player diperkecil (Full63).
- Dynamic Island: kartu tinggi mengikuti isi (measureCardH/resizeCard, Full60), lebar maks 420dp.

## Belum selesai / perlu input user
1. Link playlist web: konfirmasi domain web asli. Sisi web (playlist.html) harus ikut di-deploy.
2. Dynamic Island: user bilang pengaturan dan pratinjau belum berubah di build sebelumnya. Full68 sudah diubah, tapi BELUM DIVERIFIKASI. Minta user cek.
3. Redesign tampilan halaman Dynamic Island ("baru lagi"): belum dikerjakan. Minta referensi (screenshot Auvalys atau app lain) dan bagian yang mau diambil.
4. Tutup balik ke layar sebelumnya di semua pengaturan: minta contoh jalur konkret (dari mana, ke mana, setelah tutup balik ke mana). Navigasi di ui/navigation/AppScaffold.kt.
5. Badge untuk lagu yang di-download sebelum build ini belum ada. Tes dengan lagu stream baru atau download ulang.
6. Tombol Atur lagu di kiri player: user belum konfirmasi ikon/fungsinya sudah pas.

## Backlog dari sesi sebelumnya
- Cadangan (Akun): tombol Cadangkan sekarang, backup harian, per akun atau per perangkat, pulihkan dengan preview isi. Dasar: data/AutoBackup.kt. User sudah setuju.
- Pengaturan yang dipilih user:
  - Tampilan: 31 (animasi transisi), 34 (animasi Dynamic Island), 52 (pemutar layar penuh), 53 (latar gradien bergerak).
  - Pemutaran: 2 (saat app lain bersuara), 3 (saat Bluetooth nyambung), 4 (saat antrean habis), 6 (crossfade/langsung), 7 (lanjut dari posisi terakhir), 8 (radio dari lagu ini), 10 (lanjut otomatis saat headphone dicolok).
  - Suara: 20 (efek ruang), 21 (volume rata), 25 (kurva nada sendiri), 50 (suara 3D surround).
  - Umum: 55 (terjemahan lirik).
- Stiker suara: ditunda user.
- Tema biru Dynamic Island "Embun"/"Kristal": belum dikonfirmasi.
- Redesign Pustaka, lock screen (dibatasi sistem), banner profil, chord gitar (lisensi), login Spotify (tetap OFF), tes Android Auto, fitur lirik lanjutan, games (kuis lirik, tebak lagu, tebak intro, tebak artis, duel lagu, skor harian), crossfade.
- Domain web: user punya Rp20k untuk .my.id/.web.id. Opsional.

## Catatan
- Jangan bilang sesuatu sudah jalan kalau belum di-build atau dites di HP. Tulis yang unverified dengan jelas.
