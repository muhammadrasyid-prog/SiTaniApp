import os

os.makedirs("chapters_all", exist_ok=True)

main_tex = r"""\documentclass[10pt,a4paper,onecolumn]{article}
\input{preamble}
\usepackage{hyperref}
\hypersetup{
    colorlinks=true,
    linkcolor=blue,
    filecolor=magenta,      
    urlcolor=cyan,
    pdftitle={Panduan Lengkap Kode Proyek SITANI Mobile},
}
\raggedbottom
\begin{document}

\begin{center}
{\Large\bfseries Panduan Lengkap Kode Proyek SITANI Mobile}\\[1ex]
{\small\bfseries (Bahan Belajar \& Tanya-Jawab Dosen Penguji)}\\[0.5ex]
{\footnotesize Sistem Informasi Pengelolaan Lahan Pertanian (Yayasan Arrofi'i)}
\end{center}
\vspace{3mm}
\hrule
\vspace{4mm}

Dokumen ini disusun sebagai panduan belajar untuk memahami seluruh kode pada proyek \textbf{SITANI Mobile} (Aplikasi Android Offline-First terintegrasi dengan Backend Cloud Supabase). Disusun dengan bahasa yang sederhana, runtut, dan sesuai persis dengan arsitektur di \textit{repository} saat ini.

\tableofcontents
\newpage

\input{chapters_all/01_gambaran_umum}
\input{chapters_all/02_struktur_file}
\input{chapters_all/03_kamus_istilah}
\input{chapters_all/04_alur_kerja}
\input{chapters_all/05_penjelasan_file}
\input{chapters_all/06_komponen_ui}
\input{chapters_all/07_tanya_jawab}

\end{document}
"""
with open("bahanBelajarAll.tex", "w") as f:
    f.write(main_tex)

with open("chapters_all/05_penjelasan_file.tex", "w") as f:
    f.write(r"""\section{Penjelasan Seluruh File Proyek (Per Modul)}

Pada bagian ini, kita akan membedah direktori dan file sumber yang membentuk fondasi aplikasi SITANI.

\subsection{1. Entry Point, Manifest \& Keamanan Layar (\texttt{app/src/main/})}
\begin{itemize}
    \item \textbf{\texttt{AndroidManifest.xml}:} Bertindak sebagai 'paspor' aplikasi. Di sinilah izin akses internet (\texttt{INTERNET}) dan akses baca jaringan dideklarasikan. Juga mendefinisikan \texttt{FileProvider} yang vital untuk mengekspor dokumen CSV laporan.
    \item \textbf{\texttt{MainActivity.kt}:} Ini adalah satu-satunya \textit{Activity} di seluruh aplikasi (\textit{Single Activity Architecture}). Ia memanggil \texttt{setContent \{ SitaniTheme \{ AppRoot() \} \}} untuk membangkitkan Jetpack Compose.
    \item \textbf{\texttt{AppRoot.kt}:} Berperan sebagai \textit{Router} atau peta navigasi. Menggunakan \texttt{NavHost}, ia mendaftarkan rute (contoh: \texttt{composable("login")}, \texttt{composable("main")}). Skrip ini juga memiliki detektor reaktif yang mendengarkan event \texttt{SignOutRequested} dari \texttt{SessionManager} untuk memaksa perpindahan ke layar login.
    \item \textbf{\texttt{MainScreen.kt}:} Wadah \textit{Scaffold} utama untuk status 'Sudah Login'. Menampung layar anak dan \texttt{SitaniBottomNav}. Terdapat logika cerdas bernama \texttt{isChildRoute} yang otomatis menyembunyikan \textit{Bottom Navigation} ketika pengguna memasuki layar pengisian formulir, guna memberi ruang pada \textit{virtual keyboard} (IME).
\end{itemize}

\subsection{2. Domain Model \& Entity (Lapisan Database Lokal - Room)}
Aplikasi ini diarsiteki dengan pendekatan \textbf{Offline-First}. Seluruh data ditampung dalam *smartphone* pengguna menggunakan Room DB (\texttt{app/src/main/java/com/example/sitani/data/}).

\begin{itemize}
    \item \textbf{\texttt{AppDatabase.kt}:} File inti dari Room. Mendefinisikan \texttt{@Database(entities = [PenjualanPanenEntity::class, ...], version = 3)}. Tempat mendeklarasikan objek \texttt{Migration} untuk memperbarui kolom tabel saat ada update versi aplikasi tanpa merusak data lama pengguna.
    \item \textbf{\texttt{Entities.kt}:} Mendefinisikan kerangka tabel relasional di SQLite. Setiap kelas ditandai anotasi \texttt{@Entity(tableName = "...")}. Memuat variabel seperti \texttt{@PrimaryKey val id: String}, \texttt{val isSynced: Boolean}, dan \texttt{val deletedAt: Long?} (untuk mekanisme \textit{Soft-Delete}).
    \item \textbf{\texttt{Daos.kt}:} \textit{Data Access Object}. Semua operasi SQL (CRUD) lokal tinggal di sini. Contoh: \texttt{@Query("SELECT * FROM penjualan\_panen WHERE deletedAt IS NULL ORDER BY tanggalJual DESC")}. Setiap kueri pengembalian daftar menggunakan tipe reaktif \texttt{Flow<List<T>>} sehingga UI dapat langsung memutakhirkan diri jika baris berubah.
\end{itemize}

\subsection{3. Engine Sync, DTO \& API Ktor (Lapisan Sinkronisasi Cloud)}
\begin{itemize}
    \item \textbf{\texttt{Dtos.kt}:} \textit{Data Transfer Object}. Mewakili format struktur JSON yang diwajibkan oleh Supabase PostgREST API. Model entitas Room (lokal) akan diterjemahkan menjadi model DTO ini sebelum diunggah (\textit{Push}).
    \item \textbf{\texttt{SupabaseProvider.kt}:} Menginisialisasi \textit{singleton} dari SDK \texttt{supabase-kt} dengan \texttt{SUPABASE\_URL} dan \texttt{SUPABASE\_ANON\_KEY} proyek.
    \item \textbf{\texttt{AuthRepository.kt}:} Lapisan yang menangani sesi Supabase GoTrue. Berisi fungsi \texttt{login(email, pass)} yang membuahkan JWT Token, dan fungsi \texttt{logout()}. Ia juga memetakan galat (\textit{exception}) seperti \texttt{RestException} (password salah) atau \texttt{UnknownHostException} (tidak ada internet).
    \item \textbf{\texttt{SyncRepository.kt}:} Hati dan jantung \textit{Offline-First}. Berisi fungsi generik masif bernama \texttt{syncSatuTabel()}. Ia menangani (1) \textit{Upload} byte gambar ke \texttt{storageBucket.upload()}, (2) Menembak API REST menggunakan pola \textit{Upsert} (\texttt{postgrest[table].upsert()}), (3) Mengunduh byte gambar (\texttt{downloadAuthenticated()}), dan (4) Memecahkan konflik bentrokan data menggunakan prinsip \textit{Last-Write-Wins} berdasarkan komparasi stempel waktu \texttt{updated\_at}. Di file ini pula diimplementasikan \texttt{Mutex} (Mutual Exclusion) guna mencegah eksekusi \textit{Sync} secara ganda/brutal.
    \item \textbf{\texttt{SyncWorker.kt} \& \texttt{SyncScheduler.kt}:} Komponen \textit{WorkManager} Android. Pekerja latar belakang (\textit{background worker}) ini menghitung jeda waktu antara jam sekarang dengan jadwal sinkronisasi otomatis harian, dan meminta OS Android untuk mengeksekusi \texttt{SyncRepository.syncAll()} hanya jika \texttt{NetworkType.CONNECTED} terpenuhi.
\end{itemize}

\subsection{4. Lapisan Preferences \& Siklus Sesi}
\begin{itemize}
    \item \textbf{\texttt{SessionManager.kt}:} Berbasis \textit{SharedPreferences}, ia mengelola token JWT dan mengimplementasikan fitur \textit{auto-logout}. Melalui \texttt{ProcessLifecycleOwner}, ia melacak kapan aplikasi ditutup (masuk \textit{background}). Jika saat dibuka kembali selisih waktunya melewati 7 hari, ia menerbitkan tiket pengusiran.
    \item \textbf{\texttt{SessionGuard}:} Sub-objek dalam \textit{SessionManager} menggunakan \texttt{AtomicInteger} untuk mengetahui apakah user sedang berada di dalam layar form (\texttt{formEntered()}). Guard ini mencegah \textit{auto-logout} terjadi paksa ketika user sedang khusyuk mencatat data yang panjang.
    \item \textbf{\texttt{SyncSettings.kt}:} Mengatur preferensi penyimpanan jam jadwal (*Slot*) sinkronisasi harian dari pengurus.
\end{itemize}

\subsection{5. UI Fitur: Dasbor (\texttt{DasborScreen.kt} \& \texttt{DasborViewModel.kt})}
\begin{itemize}
    \item \textbf{DasborViewModel:} Inti dari layar utama. Ia memanfaatkan \texttt{combine()} dari *Kotlin Coroutines* untuk meleburkan 3 \texttt{Flow} data (Panen, Perawatan, Kepentingan) dan 2 state UI (Filter Bulan/Tahun). Logika penambahan Pemasukan dan pengurangan Pengeluaran dihitung \textit{on-the-fly} di HP Android tanpa perlu merepotkan server.
    \item \textbf{DasborScreen:} Menampilkan antarmuka Dasbor. Menampilkan teks Saldo Berjalan menggunakan komponen animasi \texttt{AnimatedNumberCounter} sehingga angka bergerak mekanik laiknya odometer. Di sini juga disertakan ringkasan Stok Pupuk dan 5 deret riwayat transaksi mutasi terkini.
\end{itemize}

\subsection{6. UI Fitur: Transaksi Input \& List (Contoh Modul Penjualan)}
(Pola arsitektur MVVM pada bagian ini persis sama untuk Modul Perawatan Lahan, Kepentingan Umum, Pupuk Masuk, dan Pupuk Keluar).
\begin{itemize}
    \item \textbf{\texttt{PenjualanScreen.kt} (List):} Layar daftar riwayat transaksi. Memiliki bar filter (Minggu Ini, Bulan Ini, Semua). Ada kotak teks pencarian di mana proses filtrasinya dibekali \textit{Debouncing} (\texttt{delay(300L)}) agar UI tidak membeku (*lag*) saat diketik cepat. Saat kartu digeser, muncul opsi hapus.
    \item \textbf{\texttt{PenjualanFormScreen.kt} (Input):} Layar formulir (*entry*). Menggunakan \texttt{MoneyField} canggih untuk mengolah format Rp. Dilindungi oleh logika *BackHandler* bawaan Compose yang akan membandingkan kesamaan \textit{snapshot} variabel awal dan akhir; jika ada yang diedit, muncul peringatan "Buang Perubahan?".
    \item \textbf{\texttt{PenjualanViewModel.kt}:} Mewadahi logika penyimpanan (*Save*). Ia membentuk \texttt{UUID.randomUUID()} secara lokal, memasukkan waktu mutlak \texttt{NOW()}, dan menyimpannya ke tabel Room sebagai \texttt{PenjualanPanenEntity}.
\end{itemize}

\subsection{7. UI Fitur Tambahan (Export \& Kelola User)}
\begin{itemize}
    \item \textbf{\texttt{ExportScreen.kt}:} Merangkai seluruh data menjadi berkas *Comma-Separated Values* (CSV). Disematkan injeksi \textit{escaping} (*Anti Formula Injection*) untuk mengamankan karakter awalan \texttt{=, +, -}. Kemudian menyajikannya kepada Android Intent (*Share*) melalui \texttt{FileProvider}.
    \item \textbf{\texttt{UserManagementScreen.kt}:} Khusus \textit{role} 'superadmin'. Form pendaftaran nama, email, dan *password*. Menembak operasi ke *Edge Function* backend, tidak menyimpan apapun di Room DB.
\end{itemize}

\subsection{8. Komponen Reusable \& Jetpack Compose (\texttt{ui/components/} dan \texttt{ui/layout/})}
Karena proyek menggunakan 100\% \textbf{Jetpack Compose}, seluruh UI terdesentralisasi dalam kepingan kode Kotlin, bukan *XML layout*.
\begin{itemize}
    \item \textbf{\texttt{Color.kt} \& \texttt{Theme.kt}:} Design System yang mengunci warna Yayasan (seperti \texttt{BrandPrimary = 0xFF2D7A4F}) dan mengabaikan mode \textit{Dynamic Color} OS Android.
    \item \textbf{\texttt{SitaniTopBar.kt}:} Berisi fungsi sakti \texttt{AdaptiveStatusBarEffect} yang menimpa API \texttt{WindowCompat} untuk memaksa ikon jam dan baterai berubah warna kontras jika header aplikasi memakai latar gelap.
    \item \textbf{\texttt{MoneyField.kt}:} Menginjeksi kelas \texttt{VisualTransformation} di Jetpack Compose untuk menyulap teks angka biasa (misal \texttt{5000}) menjadi teks format lokal (\texttt{Rp 5.000}) saat ditampilkan ke *user*, namun sistem di *background* tetap melihatnya sebagai \texttt{5000} bulat.
    \item \textbf{\texttt{PhotoPickerField.kt}:} Komponen yang mengeksekusi kontrak \texttt{ActivityResultContracts.PickVisualMedia} \& \texttt{TakePicture}. Memungkinkan pemilihan foto hingga maksimal 3 berkas, lalu men-serialize path file fisik-nya menggunakan string pemisah *pipe* (\texttt{|}).
    \item \textbf{\texttt{AutocompleteFormField.kt}:} Menu *dropdown* berbasis teks. Menarik rekomendasi input lampau pengguna dari *history entries* \texttt{ViewModel} secara dinamis.
    \item \textbf{\texttt{MotionSystem.kt} (Interaksi elastis):} Menciptakan modifier *extension* khusus (\texttt{Modifier.sitaniPressable}) yang menangkap *onPress* jari, memainkan \textit{Haptic Feedback} getaran, dan menyusutkan ukuran kartu ke rasio 0.97f (97\%) menggunakan animasi fisika \textit{Spring} (\texttt{dampingRatio=0.7f}).
\end{itemize}

\subsection{9. Backend Cloud (Skrip DDL, SQL \& Deno di \texttt{supabase/})}
Kode-kode ini bukan dijalankan oleh Android, melainkan dieksekusi di server *Cloud* Supabase.
\begin{itemize}
    \item \textbf{\texttt{20230501\_init.sql}:} \textit{The Holy Grail} arsitektur backend. Berisi 5 DDL PostgreSQL (\texttt{CREATE TABLE}) yang skemanya se-iras (\textit{mirroring}) dengan *Entities* Room di Android. Di sini terdapat definisi tipe \texttt{NUMERIC(15,2)} dan \texttt{TIMESTAMPTZ}.
    \item \textbf{Skrip Row Level Security (RLS):} Ditempelkan ke setiap tabel. Misal klausa \texttt{FOR ALL TO authenticated USING (auth.uid() IS NOT NULL)} yang menjamin peretas tak dikenal (*anonymous*) akan selalu ditolak (*HTTP 401/403*).
    \item \textbf{Skrip Database Triggers PL/pgSQL:} Mengikat fungsi \texttt{update\_updated\_at\_column()} untuk dieksekusi sesaat (\texttt{BEFORE UPDATE}) tabel diedit, agar klien tidak bisa mencurangi jam stempel waktu terakhir perubahan data. Juga menempelkan fungsi \texttt{handle\_new\_user()} (\texttt{AFTER INSERT}) agar setiap pendaftaran akun baru otomatis disalin (di-ekstrak) ke tabel profil publik.
    \item \textbf{\texttt{manage-users/index.ts}:} Skrip *Serverless Runtime* (Deno TypeScript) Edge Function. Mengamankan \textbf{Supabase Service Role Key} (*God-Mode*) di balik perlindungan Cloud (agar tak bocor di APK) guna memproses eksekusi pendaftaran akun pengurus dari Superadmin.
\end{itemize}
""")

with open("chapters_all/07_tanya_jawab.tex", "w") as f:
    f.write(r"""\section{Simulasi Tanya-Jawab dengan Dosen Penguji}
Berikut adalah kompilasi \textbf{34 contoh pertanyaan tajam (Kombinasi Frontend Android \& Backend Cloud)} yang sering muncul saat presentasi/sidang aplikasi \textit{Offline-First} berskala besar beserta cara menjawabnya secara teknis dan rasional.

\subsection{Wilayah Frontend (Android, Jetpack Compose, Room)}

\textbf{Q1. "Kenapa proyek ini pakai Jetpack Compose, bukan Fragment + XML Layout (seperti lazimnya)?"}\\
\textbf{Jawab:} Karena XML View System bersifat memisahkan logika UI (Kotlin) dengan kerangka (XML), yang pada ekosistem \textit{Offline-First} sering memicu \textit{NullPointerException} akibat ketidaksinkronan data dan tampilan. Jetpack Compose bersifat *Declarative* dan *State-Driven*. Artinya UI selalu mencerminkan status (*StateFlow*) dari ViewModel secara atomik. Performa render daftar dinamis (\texttt{LazyColumn}) jauh lebih gegas dan irit memori karena tidak membutuhkan komponen \textit{RecyclerView Adapter} dan \textit{ViewHolder} yang usang.

\textbf{Q2. "Coba jelaskan alur reaktivitas datanya! Bagaimana layar Dasbor bisa langsung berubah saat saya input data baru di layar lain?"}\\
\textbf{Jawab:} Kami menerapkan pola arsitektur *MVVM Reactive*. Room DAO di layer bawah mengembalikan tipe \texttt{Flow}. \texttt{DasborViewModel} menangkap aliran tersebut, menggabungkannya via \texttt{combine()}, lalu memancarkannya kembali ke Jetpack Compose sebagai \texttt{StateFlow} (\texttt{stateIn}). Fungsi \texttt{collectAsState()} di layar Compose membuatnya "berlangganan" ke aliran ini. Saat terjadi \texttt{INSERT/UPDATE} pada \textit{database SQLite lokal}, Room mengirimkan notifikasi aliran baru, dan Compose seketika akan merender ulang (Recomposition) widget saldo secara instan di baliknya, tanpa instruksi *refresh* manual.

\textbf{Q3. "Bagaimana mencegah data hilang/rusak kalau aplikasi tiba-tiba \textit{force-close} atau saya menekan \textit{back} tak sengaja di tengah pengisian form panjang?"}\\
\textbf{Jawab:} Status data formulir UI (\textit{draft}) ditampung di instance `ViewModel` sehingga datanya selamat (*survive*) jika layar terotasi secara fisik (orientasi berubah). Namun, untuk menanggulangi ketidaksengajaan klik (*accidental back press*), kami memasang \texttt{BackHandler} reaktif. Ia bertugas membandingkan \textit{snapshot} awal form dan status variabel detik ini. Jika dideteksi perbedaan (\textit{isDirty} / \textit{hasChanges}), interupsi navigasi OS akan dibajak dan layar \textit{ConfirmDialog} "Buang Perubahan?" akan dibentangkan.

\textbf{Q4. "Data transaksinya ribuan, bagaimana UI bisa mem-filter dan menghitung sisa ketersediaan stok pupuk tanpa \textit{lag}?"}\\
\textbf{Jawab:} Karena kalkulasi tersebut sepenuhnya dihitung dari gabungan agregasi di \textit{background thread} (\texttt{Dispatchers.IO}) via ViewModel. Ketika pengguna sedang mengetik input berat pemakaian pupuk, validasi pengujian melebihi \textit{stokTersedia} dijalankan murni di RAM (*Double var comparison*) yang dieksekusi dalam sepersekian milidetik, tanpa sedikitpun menyentuh I/O *database*. Eksekusinya sangat ringan, dan tombol "Simpan" pun akan seketika di-disable jika defisit terdeteksi.

\textbf{Q5. "Kenapa mengetik di kotak pencarian (Cari komoditas/transaksi) rasanya responsif walau datanya masif?"}\\
\textbf{Jawab:} Rahasianya adalah penerapan metode \textit{Debouncing} pada Jetpack Compose. Kami merangkai \texttt{delay(300L)} pada blok \texttt{LaunchedEffect(searchQuery)}. Jika pengguna mengetik kata "PUPUK" dengan cepat, fungsi \textit{query filter} ke *database* tidak akan dijalankan sebanyak lima kali (tiap huruf). *Filter* baru akan dijalankan satu kali \textbf{hanya jika} pengguna berhenti mengetik selama 300 milidetik. Hal ini menghemat sangat banyak siklus CPU.

\textbf{Q6. "Kenapa *path* foto disimpan menyatu jadi gabungan *string* pakai tanda \texttt{|} (pipe)? Bukankah ini melanggar kaidah relasional 1-to-Many SQL?"}\\
\textbf{Jawab:} Karena pada peranti *Mobile Device*, \textit{overhead join table} lebih merugikan daripada relasi. Jumlah foto lampiran telah dibatasi keras (*hard-limit*) oleh klien yayasan (maksimal hanya 3 foto per transaksi). Oleh karena itu, menyimpannya sebagai \textit{encoded string} jauh lebih ringkas, efisien di-fetch ke model tunggal memori, dan menghemat beban \texttt{SELECT JOIN} secara drastis saat antarmuka (*LazyColumn*) merender *thumbnail* galeri di antarmuka pengurus.

\textbf{Q7. "Bagaimana cara merender angka desimal yang ramah manusia (seperti koma vs titik), namun tidak merusak perhitungan di *background*?"}\\
\textbf{Jawab:} Komponen \texttt{MoneyField} menyuntikkan kelas \texttt{VisualTransformation} di Jetpack Compose. Artinya, Compose akan merender sebuah "topeng visual" yang secara ajaib menyisipkan titik ribuan (misal: "Rp 5.000.000") di mata pengurus. Namun di *layer backend* dan *database*, angka itu tidak pernah diutak-atik, dan tetap dipelihara utuh sebagai bentuk mentah \texttt{5000000} murni (tanpa \textit{casting} string). Demikian juga parser *replace(",", ".")* menangani desimal kilogram Indonesia menjadi kalkulasi baku \texttt{Double}.

\textbf{Q8. "Apa yang terjadi jika saya iseng spam / pencet tombol 'Sinkron' berkali-kali dengan jari yang sangat cepat?"}\\
\textbf{Jawab:} Aplikasi tidak akan \textit{crash} dan tidak akan ada transmisi *request* data ganda. Hal ini karena di *layer* terdalam \texttt{SyncRepository}, keseluruhan operasi \textit{push/pull} dilindungi oleh dinding antrean asinkron \textbf{\texttt{Mutex.withLock}} (\textit{Mutual Exclusion}) dari pustaka *Kotlin Coroutines*. Penekanan tombol yang kedua, ketiga, dst, hanya akan tertahan di status \textit{suspend} (tertunda) pada gerbang depan, dan baru diperbolehkan lewat setelah eksekusi pengiriman yang pertama mengabarkan *release/selesai*.

\textbf{Q9. "Bagaimana aplikasi mendeteksi pengguna \textit{idle} (tidak dipakai) dan harus me-logout otomatis, padahal aplikasinya sedang ditutup?"}\\
\textbf{Jawab:} Aplikasi dibekali pendengar sistem (*Observer*) melalui \texttt{ProcessLifecycleOwner} bawaan OS Android. Saat pengguna berpindah ke *home screen* HP (aplikasi \textit{background}), ia mencatat jam atomik (\textit{timestamp}). Saat aplikasi kelak dibuka lagi ke layar aktif (\textit{foreground}), ia mengecek selisih durasi jam ini. Jika terlampaui (jatuh tempo > 7 Hari), *event \texttt{SignOutRequested}* dipancarkan ke Navigator.

\textbf{Q10. "Bagaimana mencegah Auto-Logout di atas agar tidak menendang pengurus yang sedang fokus 10 menit mengetik catatan laporan yang sangat panjang?"}\\
\textbf{Jawab:} Ada sub-kelas \texttt{SessionGuard} bertenaga \texttt{AtomicInteger} yang memancarkan sinyal boolean \textit{Busy}. Setiap *Screen Form* akan mengumandangkan \texttt{formEntered()} saat terbuka dan \texttt{formExited()} saat ditutup. Sinyal \textit{auto-logout} dari sistem *LifecycleOwner* akan mem-Veto (*delay*) pembersihan token, jika mengetahui bahwa status *guard* tersebut masih mencatatkan angka kesibukan pengisian formulir.

\textbf{Q11. "Kalau saat proses sinkronisasi otomatis, unggah foto bukti terputus karena kuota data habis, apa nasib data teks teks laporannya?"}\\
\textbf{Jawab:} Data teksnya pun dibatalkan pengunggahannya (\textit{Skipped}) pada rotasi sinkronisasi menit itu. Kueri \textit{REST Upsert} hanya dieksekusi JIKA fungsi *upload storage* selesai dan me-\textit{return} URL cloud. Dengan begitu, status bendera \texttt{isSynced} di Android akan dipertahankan tetap \texttt{0} (false). Nanti malam atau saat koneksi kembali prima, \textit{engine} akan otomatis mencoba lagi mengirim keseluruhan data (foto + teks) itu secara utuh.

\textbf{Q12. "Bagaimana kalau besok Yayasan minta ditambahkan form baru bernama 'Pajak Lahan'? Apa database lokal di HP pengguna lama akan hancur jika di-update?"}\\
\textbf{Jawab:} Kita sudah membekali \texttt{AppDatabase} dengan fasilitas skema \textbf{\texttt{Migration}}. Alih-alih menghancurkan (\textit{destructive-fallback}), kita akan menaikkan \texttt{version = 4}, lalu menanamkan objek injeksi SQL (\textit{ALTER TABLE ... ADD COLUMN pajak}) khusus untuk migrasi dari versi 3 ke 4. Seluruh laporan lama yang sudah dicatat pengguna di HP tidak akan hilang sedikit pun.

\textbf{Q13. "Kenapa saat form dibuka, *Bottom Navigation Bar* (tab-bar) yang tadinya ada di bawah jadi ikut hilang?"}\\
\textbf{Jawab:} Kami mendaftarkan utilitas kondisional (\texttt{isChildRoute}) di komponen *Scaffold*. Saat *Route* navigasi yang aktif terdeteksi bertipe *child/form*, maka argumen \texttt{bottomBar} dari Compose akan ditiadakan sesaat. Langkah taktis ini mencegah antarmuka *soft-keyboard virtual* Android berdesakan dengan batang navigasi bawah saat pengurus mau mengetik nominal uang.

\textbf{Q14. "Bagaimana warna status-bar OS Android (Ikon Jam \& Baterai di pucuk atas) bisa pintar ikut ganti warna hitam / putih sesuai background aplikasi kita?"}\\
\textbf{Jawab:} \textit{Jetpack Compose} disuntik utilitas \texttt{AdaptiveStatusBarEffect} yang berinteraksi langsung dengan API sistem \texttt{WindowCompat.getInsetsController}. Ketika aplikasi memuat halaman ber-header hijau gelap (\texttt{isDarkHeader}), variabel bool OS \texttt{isAppearanceLightStatusBars} otomatis disetel ke \texttt{false}, yang memaksa HP memutihkan ikon-ikon sistem tersebut agar tercapai kontras tinggi.

\textbf{Q15. "Kenapa berbagi ekspor berkas CSV (*Share*) harus menggunakan \texttt{FileProvider}? Bukankah bisa langsung kirim link *path* lokalnya saja?"}\\
\textbf{Jawab:} Berdasar pada hukum keamanan *Android Nougat (API 24)* ke atas, *OS Android* memblokir dan melarang keras pengiriman lokasi absolut memori internal (\texttt{file://}) antar-aplikasi (\textit{FileUriExposedException}). Agar aman, *path* \texttt{/cache/laporan.csv} tersebut kami bungkus ke dalam abstraksi kontainer (\texttt{FileProvider}), menyulapnya menjadi tipe URI \texttt{content://}, sekaligus menempelkan stempel izin pembacaan sementara (\texttt{FLAG\_GRANT\_READ\_URI\_PERMISSION}) kepada aplikasi target penerima (misal: Aplikasi Telegram).

\textbf{Q16. "Saat laporan di-ekspor ke *.CSV*, bagaimana cara mengamankan file agar saat dibuka Excel tidak mengeksekusi rumus macro yang jahat (\textit{Formula Injection})?"}\\
\textbf{Jawab:} Pada saat \textit{Generate Data} CSV berlangsung, fungsi \texttt{csvEscape()} kami diaktifkan. Algoritmanya mendeteksi apakah karakter awal setiap kolom berisi \texttt{=, +, -}, atau \texttt{@}. Jika iya, sistem akan menyisipkan karakter *kutip tunggal* awalan (\texttt{'}), memaksa aplikasi perenderan CSV (Ms. Excel / Google Sheets) memperlakukan sel itu sebagai \textit{String} teks harfiah yang bodoh, bukan mengeksekusinya sebagai sintaks kalkulasi.

\textbf{Q17. "Dari mana fitur pengisi teks-otomatis (*autocomplete*) komoditas atau pencari nama pembeli mendapatkan data rekomendasi historisnya?"}\\
\textbf{Jawab:} Komponen UI kami (\texttt{AutocompleteFormField}) didesain cerdas. Ia menyedot aliran reaktif dari \texttt{ViewModel} yang melakukan \texttt{SELECT DISTINCT} unik terhadap kolom sejarah isian pada Room Database masa lampau milik pengurus tersebut. Ini menciptakan \textit{self-learning dictionary} tanpa harus merepotkan basis data \textit{cloud} sedikit pun.

\subsection{Wilayah Backend (Supabase, API, Database Cloud, \& Sinkronisasi)}

\textbf{Q18. "Mengapa menggunakan Backend-as-a-Service (Supabase) dan bukan merancang \textit{backend REST API custom} (seperti Node.js/PHP Laravel) sendiri?"}\\
\textbf{Jawab:} Aplikasi *Offline-First* tidak butuh *controller* HTML. Ia hanya bergantung pada kecepatan dan konsistensi skema JSON REST API dengan DDL (Data Definition Language) tabel. Supabase menghadirkan PostgreSQL v15 yang diperkuat oleh \textbf{PostgREST Engine}. Mesin *Haskell* ini langsung mengubah *Table \& Function SQL* di *database* menjadi *endpoint API* secara magis dan \textit{auto-generated}. Keputusan ini menghemat 70\% porsi waktu *Development API* dan secara dramatis membasmi peluang cacat kode (*human bug error*).

\textbf{Q19. "Apa yang terjadi jika ada yang membongkar (*reverse engineering*) kode Android kita dan menemukan Kunci Publik Supabase (*Anon Key*)?"}\\
\textbf{Jawab:} Mereka tetap tidak akan bisa melihat data. Kunci Anonim (*Anon Key*) yang dititipkan di Ktor Client sejatinya \textbf{TIDAK MEMILIKI HAK AKSES}. Di lapisan PostgreSQL, fitur \textbf{Row Level Security (RLS)} telah menyegel tabel dan memblokir 100\% trafik internet masuk. Jika seseorang meminta (*request*) data hanya berbekal *Anon Key*, RLS akan memukul mundur (*HTTP Unauthorized*) atau membalasnya dengan array baris kosong (\texttt{[]}). Mereka WAJIB menyertakan stempel \textit{JWT Token Authenticated} (hasil Login) yang sah dalam kueri HTTP-nya.

\textbf{Q20. "Kenapa menggunakan tipe data SQL \texttt{NUMERIC(15,2)} untuk angka finansial uang (Rupiah)? Mengapa bukan tipe \texttt{FLOAT} atau \texttt{REAL} standar biasa?"}\\
\textbf{Jawab:} Tipe arsitektur biner \texttt{FLOAT} (berbasis standar IEEE 754) dirancang untuk kecepatan grafis dan tidak mampu memelihara nilai fraksi desimal uang manusia secara eksak. Sering kali Rp 1.000.000 berubah (*rounding error*) menjadi 999.999,99 di dalam CPU. Sedangkan, tipe \texttt{NUMERIC} atau \texttt{DECIMAL} di PostgreSQL menjamin eksekusi \textit{fixed-point arithmetic} di mana presisi angka tetap tak goyah, sesuai dengan spesifikasi ketat kelas *Fintech*.

\textbf{Q21. "Apa perlindungan yang ada di Supabase Storage sehingga orang luar tidak bisa membobol dan mengunggah aplikasi *Malware* (virus .apk / script jahat .sh) berkedok foto?"}\\
\textbf{Jawab:} Pertama, *Bucket Storage* 'bukti' kami disegel ke model \textit{Private}, artinya tidak ada siapapun (meski tahu URL-nya) yang bisa mengunduhnya tanpa *JWT Token*. Kedua, di tingkat server kami menanamkan \textbf{MIME Type Constraint Validation}. Server cloud akan membaca DNA *byte* asli dokumen, dan hanya mengizinkan lewat \textit{payload} yang sah sebagai struktur DNA \texttt{image/jpeg} dan \texttt{image/png}. Semua percobaan unggah lain (\textit{Malware}) akan diusir (HTTP 400 Bad Request).

\textbf{Q22. "Sistem *Offline-First* tidak bisa pakai ID Auto-Increment biasa dari server. Mengapa arsitektur UUID v4 dipilih, dan mengapa *generate*-nya dilakukan di HP Android, bukan di server?"}\\
\textbf{Jawab:} Jika menggunakan tipe *Auto-Increment* ID berurut (1, 2, 3), HP-A yang sedang *offline* (tak ada internet) dan HP-B yang juga *offline* bisa sama-sama menyisipkan data baru bernomor ID=14. Saat sinyal pulih, terjadilah perang perebutan (Bentrok/Collision ID). Sebaliknya, HP langsung meracik kode identitas 128-bit unik (UUID v4) via lokal \texttt{java.util.UUID}. Jadi, meski tak ada internet, HP bisa memaku data teks dan foto pada ID UUID murni miliknya, dan menyemburkannya ke Server Supabase saat *online* tanpa sedikitpun rasa takut bentrok dengan kiriman data dari HP lain.

\textbf{Q23. "Bagaimana *Backend API PostgREST* tahu apakah \textit{request} sinkronisasi ini berniat menyisipkan 'Transaksi Baru', atau justru ingin 'Memperbarui Transaksi Lama' tanpa harus mengeceknya satu per satu dari dua sisi aplikasi?"}\\
\textbf{Jawab:} Klien Android menembak API *PostgREST* melalui fungsi cerdas bermode \textbf{Upsert}. Di jantung PostgreSQL, kueri tersebut diredirect menjadi perintah pamungkas: \texttt{INSERT ... ON CONFLICT (id) DO UPDATE}. Jika UUID itu belum tercatat sama sekali, maka ia dieksekusi sebagai penyisipan baru. Jika UUID itu ternyata menimbulkan letupan *conflict* karena dulunya sudah pernah ada, maka klausa perintah itu otomatis melompat masuk ke rute penimpaan (pembaruan data teranyar).

\textbf{Q24. "Bagaimana jika ada Pengurus A yang secara *Hacker/Manual* mengedit data lawas pakai API, lalu menipu (*spoof*) variabel \texttt{updated\_at} menjadi waktu palsu?"}\\
\textbf{Jawab:} Untuk menumpas penipuan manipulasi waktu *update* dari Android/Klien manapun, kami membangun dan mempekerjakan \textbf{Database Trigger PL/pgSQL} di PostgreSQL. Ia bertipe \texttt{BEFORE UPDATE}. Artinya sebelum data dari klien benar-benar mendarat di *Storage Disk*, trigger (*interceptor*) ini mencegatnya, menampar wajah kuerinya, dan secara paksa menimpa kolom \texttt{NEW.updated\_at} menjadi \texttt{NOW()} yang bersumber mutlak dari jam super akurat *atomic-clock* milik peladen *cloud*. Klien tidak berdaya melawannya.

\textbf{Q25. "Apa kelemahan fatal dari metode Soft-Delete (cuma dicap \texttt{deleted\_at}), dan bagaimana tim mengatasi kiamat lambat kueri pencarian akibat sampah data?"}\\
\textbf{Jawab:} Konsekuensi tak bisa men-*drop/delete* baris selamanya adalah kapasitas disk cepat bocor, dan pemrosesan `SELECT` akan terus menerus menanggung beban filter (\texttt{WHERE deleted\_at IS NULL}) yang memperberat RAM server. Senjata rahasia kami adalah membuat \textbf{Partial Index (B-Tree Index)} di PostgreSQL. Index ini sengaja dibikin 'cacat', alias hanya memindai data-data yang masih segar dan belum dihapus. Hasilnya, \textit{query engine} Supabase sama sekali tidak menoleh ke arah baris yang terhapus saat memfasilitasi panggilan *Pull Sinkronisasi* klien Android.

\textbf{Q26. "Bagaimana logika Edge Function \texttt{manage-users} sanggup mendaftarkan User baru ke dalam GoTrue Auth Supabase tanpa terbendung perlindungan RLS sendiri?"}\\
\textbf{Jawab:} Kunci \textit{Service Role} Supabase (*God-Mode Key* super administrator) dititipkan aman-aman di Environment Secret pada ruang virtual Deno Supabase (Tidak pernah tertulis di HP Android). Ketika \textit{Edge Function} menerima JSON \textit{request} pembuatan akun, ia menyamar membungkus dirinya menggunakan *Service Role Key* ini sebelum mengetuk pintu \textit{Admin Auth API} Supabase. Pintu (*Bypass RLS*) pun langsung dibukakan dan akun ditancapkan seketika.

\textbf{Q27. "Pendaftaran baru Supabase Auth cuma menyimpan nama ke \texttt{user\_meta\_data} rahasia di skema \texttt{auth}. Bagaimana informasi profil ini bisa ajaib pindah ke layar daftar pengguna di Android?"}\\
\textbf{Jawab:} Kami mendengarkan *Event* lewat pengerahan \textbf{Trigger Database} bertipe \texttt{AFTER INSERT ON auth.users}. Sesaat setelah identitas user baru terbentuk di ekosistem \texttt{auth}, trigger memanggil fungsi yang bertugas mengesktrak (menggunakan *json operator* \texttt{->>}) isi variabel \texttt{"nama"}, lalu memasukkannya secara diam-diam dan rapi ke barisan tabel publik \texttt{public.profiles}. Ini membuat profilnya siap dibaca oleh aplikasi.

\textbf{Q28. "Bolehkah siapapun orang umum mendaftar (*Sign-Up*) jadi pengurus lewat pintu depan API Supabase?"}\\
\textbf{Jawab:} Terlarang keras. Konfigurasi GoTrue API di Dashboard Supabase secara statis (*hard-coded*) telah memblokir semua pendaftaran mandiri *publik* (Disable Signup). Akses pembentukan identitas hanya bisa didikte oleh campur tangan khusus (melalui perantara Edge Function Superadmin). Ini melindungi instansi yayasan dari gelombang pendaftaran massal/spam entitas tak dikenal.

\textbf{Q29. "Kalau HP Pengurus A sedang liburan di Jayapura (WITA), dan Pengurus B di Bandung (WIB), apakah sinkronisasi datanya tidak akan berantakan waktu catatannya?"}\\
\textbf{Jawab:} Tidak akan tergores sama sekali. Kolom tanggal waktu kami memakai tipe ke-Tuhanan, yaitu \texttt{TIMESTAMPTZ} (Timestamp with Time Zone). Server PostgreSQL mengonversi segalanya menjadi patokan zona murni \textit{Coordinated Universal Time (UTC)}. Saat diunduh kembali, OS Android akan dengan rapi mencerna data mentah absolut UTC tersebut dan menyesuaikannya secara *on-the-fly* dengan zona kacamata HP yang merendernya (misal berubah visual menjadi WIB di HP si B).

\textbf{Q30. "Bagaimana Backend menghandle serangan \textit{Brute-Force Ping} (Ribuan *Request* detik yang membombardir Sinkronisasi dari luar)?"}\\
\textbf{Jawab:} Integrasi internal \textit{PostgREST} yang diproteksi *API Gateway* punya sistem pertahanan *Rate Limiting* kokoh. Apabila satu *IP Address* / satu identitas terlalu ngamuk meminta permintaan data yang tak wajar, benteng *gateway* API Supabase akan men-*cut-off* lalu lintasnya, lalu melontarkan tameng respons berwujud \texttt{HTTP 429 Too Many Requests}. Aplikasi klien (Repository) kami secara otomatis melucuti respon 429 ini menjadi pop-up peringatan sopan ke user "Terlalu banyak percobaan. Silakan rehat."

\textbf{Q31. "Apakah PostgreSQL Supabase tidak akan pecah/down RAM-nya kalau ratusan klien HP *Connect* dan merender dasbor sekaligus?"}\\
\textbf{Jawab:} PostgreSQL tulen itu mewarisi kelemahan arsitektur (*process-per-connection*) di mana tiap kaitan HP memeras RAM besar. Beruntung Supabase menyediakan komponen pendamping \textbf{PgBouncer Connection Pooling}. Ia adalah *Proxy Manager* penadah koneksi masuk. Daripada buka 100 *database connection*, PgBouncer meminjamkan (*multiplexing*) hanya segelintir sambungan aktif secara bergiliran super cepat ke 100 kueri HP secara *Transaction Mode*, membuat memori peladen sangat lenggang dan tak tersiksa.

\textbf{Q32. "Bagaimana nasib keamanan dokumen Yayasan jika Peladen Supabase mengalami kebakaran, meledak, atau tersambar kiamat digital?"}\\
\textbf{Jawab:} Supabase rutin menggelar sistem mitigasi \textit{Automated Daily Backups} (Pencadangan snapshot murni). Jika sistem rusak tergores parah atau di-*Drop* total databasenya oleh staf tak bertanggung jawab, *Superadmin* Infrastruktur Yayasan bisa membangkitkan dan memutar keping waktu ke hitungan nanodetik dari *Backup Snapshot* hari kemarin melalui *Point-in-Time Recovery (PITR)* di Dasbor Cloud.

\textbf{Q33. "Bagaimana Performa Kueri *Database Server* untuk merender dan menjumlah uang nominal jutaan rupiah di layar Dasbor aplikasi?"}\\
\textbf{Jawab:} Faktanya, \textbf{Kami sama sekali tidak melakukan satupun kueri SUM/Agregasi di sisi Server}. Semua kueri `SUM` dibebankan murni 100\% kepada sirkuit *Chip RAM Processor* (*SQLite Kotlin Flow*) di dalam genggaman *Smartphone* si Pengurus. Dengan memindahkan beban komputasi besar ke Klien (Android), performa kalkulasi Dasbor berjalan instan di kecepatan cahaya, sementara \textit{Compute Backend Load} peladen cloud menjadi tiada (\textit{Zero\% Compute}). Backend murni hanya bertindak sebagai fasilitator sinkron *sync JSON*.

\textbf{Q34. "Apa bahayanya Token JWT jatuh/dimaling orang? Apakah ia bisa mengambil uang yayasan selama-lamanya?"}\\
\textbf{Jawab:} Hukum Kriptografi GoTrue Supabase merakit \textit{JWT Token} dengan komponen pembunuh waktu \texttt{exp} (Expired). Saat ini token diset untuk mati setelah durasi singkat (misal 1 jam). Jika HP diretas dan file token-nya dicuri dari *SharedPreferences*, si maling mentok hanya sanggup berkeliaran maksimal sisa 1 jam saja. Klien *app* asli dibelakang layar menggunakan keping cadangan \textit{Refresh Token} untuk ditukarkan menjadi *JWT Valid* baru tanpa disadari pemakai aslinya.
"""
)
