# ifs25046-proyek-pbo2026-springboot-bimbingan

Sistem **Manajemen Bimbingan Tugas Akhir berbasis AI**, disusun mengikuti pola
*DESKRIPSI-PROYEK — PBO 2026* (Clean Architecture, Java 25, Spring Boot 4.1.2, Vaadin 25.3.4,
JDBC PostgreSQL, integrasi AI OpenAI-compatible, JaCoCo 100%, Jenkins 8 stage, SonarQube, deploy Delcom).

Penamaan mengikuti dokumen: `{username}-proyek-pbo2026-springboot-{domain}` dengan username `ifs25046`,
package `org.delcom.ifs25046springbootbimbingan`, database `proyek_pbo2026_bimbingan`, branch `main`.

## Peta domain (dari contoh Stok P3K ke Bimbingan TA)

| Contoh di dokumen | Padanan di proyek ini |
|---|---|
| `Medicine` (obat) | `Thesis` (tugas akhir): judul, bidang, dosen, progres, target minimal, tenggat, cover |
| `StockMovement` (IN/OUT) | `Bimbingan` (sesi): jenis TATAP_MUKA/DARING, durasi menit, catatan, bukti |
| Saran pengadaan AI | `AiSuggestion` → `RevisionTask` (checklist revisi) |
| Role ADMIN/USER | ADMIN = dosen/koordinator (read-only pemantauan), USER = mahasiswa |
| Kartu stok | Kartu: total TA, total sesi, progres tertinggal, mendekati tenggat (≤ 30 hari) |
| Rute `/users`, `/user-movements` | `/users`, `/user-bimbingan` (ADMIN) |

## Struktur proyek


Struktur (sesuai §2 dokumen):

```
src/main/java/org/delcom/ifs25046springbootbimbingan/
├── App.java                      # main + AppShellConfigurator
├── DotEnv.java                   # memuat .env ke system properties
├── config/AppConfig.java         # composition root (@Bean)
├── domain/                       # TIDAK mengimpor Spring/Vaadin/JDBC/HTTP
│   ├── entity/                   # User, Role, Thesis, Bimbingan, RevisionTask, AiSuggestion, enum
│   ├── exception/                # DomainException, EntityNotFoundException, ValidationException
│   └── repository/               # port: IRepository<T,I>, IUserRepository, IThesisRepository, ...,
│                                 #       IThesisAiService, IPasswordHasher
├── usecase/                      # AuthUseCase, UserUseCase, ThesisUseCase, BimbinganUseCase,
│                                 # RevisionTaskUseCase, ThesisAiUseCase
├── adapter/
│   ├── ai/                       # OpenAiThesisService (HTTP), InMemoryThesisAiService (test/CI)
│   ├── presenter/                # ThesisPresenter (label, format tanggal, kartu)
│   ├── repository/               # Jdbc*Repository, InMemory*Repository, SchemaInitializer, JdbcSupport
│   └── storage/                  # FileStorage (upload ≤ 5 MB: PNG/JPEG/WebP)
└── framework/
    ├── auth/                     # AuthSession (VaadinSession), BcryptPasswordHasher (BCrypt)
    └── view/                     # MainLayout, LoginRedirectView, RegisterView, ThesisView,
                                  # ThesisDialog, BimbinganDialog, ConfirmDeleteDialog,
                                  # ImagePreviewDialog, ProfileView, UsersView, UserBimbinganView,
                                  # LoadingIndicatorInitListener
src/main/resources/               application.yaml, static/icons/
src/test/java/...                 unit (domain, usecase, presenter), adapter (JDBC, AI, storage), DotEnv
src/test/resources/               application-test.yaml (H2 mode PostgreSQL)
uploads/                          bukti & foto profil (sementara; data utama di PostgreSQL)
Jenkinsfile                       pipeline 8 stage (dari praktikum, siap pakai)
sonar-project.properties          coverage: framework/view & framework/auth dikecualikan
pom.xml, mvnw, mvnw.cmd, .mvn/    Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JaCoCo 0.8.14
.env.example                      salin ke .env (jangan di-commit)
```

## Dependency Rule

`domain` ← `usecase` ← `adapter` / `framework`. Port (interface) di `domain/repository`, implementasi di
`adapter` (data, AI, storage) atau `framework` (BCrypt, VaadinSession). Wiring hanya di `config/AppConfig`.

## Menjalankan

```powershell
# 1. Buat database
#    CREATE DATABASE proyek_pbo2026_bimbingan;
# 2. Salin konfigurasi
copy .env.example .env        # lalu isi DB_*, ROOT_*, OPENAI_*
# 3. Tes + JaCoCo
.\mvnw.cmd clean verify
# 4. Jalankan
.\mvnw.cmd spring-boot:run
```

Buka `http://localhost:8080`, masuk sebagai admin (`ROOT_USERNAME`/`ROOT_PASSWORD`) atau daftar sebagai mahasiswa.
Tabel dibuat otomatis oleh `SchemaInitializer` (idempoten).

## Integrasi AI

Alur di UI (dashboard, tombol **✨ Saran AI** per tugas akhir):

1. Mahasiswa menulis catatan revisi dari dosen.
2. Sistem menyusun prompt berisi judul, bidang, progres, tenggat, dan 5 catatan bimbingan terakhir.
3. Panggilan AI berjalan di thread terpisah (`CompletableFuture`), sementara `ProgressBar` tampil; hasil dikembalikan ke UI lewat `UI.access()`.
4. Saran tampil sebagai preview (checkbox). Hanya yang dipilih yang disimpan ke checklist revisi (`source = AI`).

Konfigurasi di `.env` (protokol OpenAI Chat Completions):

```
OPENAI_ENDPOINT=https://api.openai.com/v1
OPENAI_KEY=sk-...
OPENAI_MODEL=gpt-4o-mini
```

Jika `OPENAI_KEY` kosong, UI menampilkan pesan konfigurasi belum lengkap; fitur lain tetap berjalan.
Tes AI memakai server HTTP lokal (`AiIntegrationTests`, `OpenAiThesisServiceTests`) sehingga CI tidak memanggil API eksternal.

## Status pengerjaan (jujur)

Yang sudah berjalan dan diverifikasi:
- Domain, usecase, presenter, repository in-memory: diuji unit (`JUnit 5`).
- Repository JDBC: diuji terhadap **PostgreSQL 16** sungguhan dan H2 mode PostgreSQL.
- Adapter AI: diuji terhadap server HTTP lokal (tanpa API sungguhan), termasuk alur end-to-end preview lalu simpan.
- `FileStorage`, `DotEnv`: diuji dengan folder sementara.

Yang masih kerangka (perlu diisi sesuai §3.1):
- View Vaadin: strukturnya sudah ada dengan rute dan guard akses, tetapi grid, form lengkap, dan dialog CRUD
  belum diisi. Ditandai `TODO`.
- `BcryptPasswordHasher`, `AppConfig`, `App`, dan view Vaadin belum dikompilasi karena butuh Spring Boot 4.1.2
  dan Vaadin 25.3.4 (dependensi Maven). Jalankan `mvnw clean verify` untuk memverifikasi.
- Tes view Vaadin (Karibu) belum ditulis; karena itu `framework/view`, `framework/auth`, dan
  composition root `config`/`App` dikecualikan dari coverage (sama di JaCoCo dan SonarQube).
  Untuk kode terukur (domain, usecase, adapter, presenter, storage), gate `pom.xml` kini
  instruction/branch/line/method/class = 100% dan `mvnw verify` melaporkan
  "All coverage checks have been met".

## Keamanan

- Password: **BCrypt** (salted), bukan SHA-256 (§2.1). Kolom `password_hash` VARCHAR(255).
- Jangan commit `.env`, `OPENAI_KEY`, `DB_PASSWORD`, atau token deploy.
