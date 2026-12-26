# Авторизация: тапсырма (ЖИ-ге беруге дайын)

> **Қалай қолдану:** осы файлды толық көшіріп, ЖИ-ге (Claude, ChatGPT т.б.) жіберіңіз: «Осы тапсырманы қадам-қадаммен орында. Әр қадамнан кейін маған не өзгергенін түсіндір». Жобаның өзін (zip) де ашып беріңіз. Код жазылған соң **өзіңіз түсініп алыңыз**: қорғауда сізден сұрайды.
>
> **Дизайн:** Figma, бет «MuzKatalog», бөлім «6 · Авторизация (Auth)»:
> https://www.figma.com/design/doQIiOu7cU2FJzNAS1rCIv?node-id=239-4224
> Прототип: Present ▶ → «Әуен каталогы — авторизация».

---

## 1. Контекст

- Жоба: «Әуен каталогы», Android, Kotlin + Jetpack Compose, MVVM, Room, Retrofit, қолмен DI (`di/AppContainer.kt`), навигация `ui/navigation/AppNavigation.kt`.
- Интерфейстегі барлық мәтін **қазақша** және тек `res/values/strings.xml` арқылы. Код түсініктемелері де қазақша.
- UI ережелері `DESIGN.md`-да: тек токендер (`Spacing`, `MaterialTheme.colorScheme`, `MaterialTheme.typography`), жаңа түс немесе қатаң сан жазбау.
- **Жаңарды:** төмендегі «Сервер жоқ» деген шарт өзгерді. Supabase бапталса, аккаунт серверде болады және тіркелгенде поштаға код келеді (`CloudAuthRepository`, `CodeScreen`).
- **Іске асырылды (2026-12-22).** Спецификациядан айырмасы: minSdk 26 (PBKDF2WithHmacSHA256 одан төменде жоқ), Snackbar орнына Toast, миграция тесті 1-нұсқа базасын қолмен жасайды.
- Тек курста өтілген құралдар. **Жаңа кітапхана қоспау** (Firebase, Hilt, DataStore жоқ).

## 2. Не жасаймыз (қысқаша)

Жергілікті аккаунт: пайдаланушылар Room-да сақталады, құпия сөз **хэш** түрінде (ашық мәтін ешқашан сақталмайды). Әр пайдаланушы өз плейлисттері мен рецензияларын ғана көреді. Сервер жоқ, интернетсіз де жұмыс істейді.

> Допущение: «Құпия сөзді ұмыттым» жоқ, себебі серверсіз поштаға хат жібере алмаймыз. Қорғауда осыны айтыңыз.

## 3. Экрандар (Figma-мен бірдей)

| Экран | Маршрут | Не бар |
|---|---|---|
| Кіру | `login` | Иконка (көлденеңінен ортада), «Қош келдіңіз», түсініктеме, «Электрондық пошта», «Құпия сөз» (көз белгішесі көрсетеді/жасырады), «Кіру» батырмасы, «Аккаунтыңыз жоқ па? Тіркелу» |
| Кіру / Қате | – | Құпия сөз өрісі қызыл, астында қате мәтіні |
| Кіру / Жүктелу | – | Батырма сөнген, мәтіні «Кіріп жатыр…» |
| Тіркелу | `register` | «Артқа», түсініктеме, «Атыңыз», «Электрондық пошта», «Құпия сөз» + «Кемінде 8 таңба», «Құпия сөзді қайталаңыз», «Аккаунт жасау», «Аккаунтыңыз бар ма? Кіру» |
| Тіркелу / Қателер | – | Әр қате өз өрісінің астында, батырма сөнген |
| Іздеу | `search` (бар) | Іздеу өрісінің оң жағында аккаунт белгішесі (`Icons.Outlined.AccountCircle`, `contentDescription` = «Профиль») |
| Профиль | `profile` | Төменде 3.1 бөлімі |
| Атын өзгерту | диалог | «Атыңыз» өрісі (40 таңбаға дейін, санағыш), «Бас тарту» / «Сақтау» |
| Құпия сөзді өзгерту | `profile/password` | Қазіргі құпия сөз, жаңа құпия сөз + «Кемінде 8 таңба», қайталау, төменде «Құпия сөзді сақтау» |
| Тақырып | диалог | Радио: «Жүйе бойынша» / «Ашық» / «Қараңғы», таңдау бірден қолданылады, «Бас тарту» |
| Кэшті тазалау | диалог | «Кэшті тазалайсыз ба?», «Бас тарту» / «Тазалау» (қызыл) |
| Аккаунтты өшіру | диалог | Құпия сөзбен растау, «Бас тарту» / «Өшіру» (қызыл) |
| Қолданба туралы | `profile/about` | Иконка, «Әуен каталогы», «Нұсқа 1.0», сипаттама, деректер көзі, бастапқы код (GitHub сілтемесі), команда |
| Шығу диалогы | диалог | «Аккаунттан шығасыз ба?», мәтін, «Бас тарту» / «Шығу» |

### 3.1 Профиль экраны (жоғарыдан төмен)

1. TopBar «Профиль» + «Артқа».
2. Дөңгелек аватар (аттың бас әрпі), аты, поштасы.
3. Екі карточка: «3 плейлист», «3 рецензия». Басқанда сәйкес бетке өтеді (`playlists`, `reviews`).
4. **Аккаунт** тобы: «Атын өзгерту» (қосымша мәтін – қазіргі аты), «Құпия сөзді өзгерту».
5. **Қолданба** тобы: «Тақырып» (қазіргі таңдау), «Кэшті тазалау», «Қолданба туралы» (`BuildConfig.VERSION_NAME`).
6. «Аккаунттан шығу» (Tonal батырма, `Icons.AutoMirrored.Outlined.Logout`).
7. «Аккаунтты өшіру» – қызыл жол, ең төменде.

Әр жол – Material 3 `ListItem` (биіктігі ≥ 56 dp, бүкіл жол басылады), сол жақта белгіше, оң жақта `ChevronRight`. Мазмұн `verticalScroll`.

Не істейді:
- **Атын өзгерту:** `UserDao.updateName`. Бос ат сақталмайды.
- **Құпия сөзді өзгерту:** қазіргісі дұрыс болса ғана жаңа salt + хэш сақталады. Қате болса – `auth_error_current_password`.
- **Тақырып:** `SessionStore`-дағы SharedPreferences-ке `theme = system|light|dark`. `MainActivity` осыны оқып, `MuzKatalogTheme(darkTheme = …)` береді (`Theme.kt`-та `darkTheme` параметрі бар).
- **Кэшті тазалау:** `MusicDao.deleteOldSearchResults(Long.MAX_VALUE)` және `deleteOldTracks(Long.MAX_VALUE)`; плейлисттегі тректер өшпейді (`deleteOldTracks` оларды өзі өткізіп жібереді). Соңында Snackbar «Кэш тазаланды».
- **Аккаунтты өшіру:** құпия сөз дұрыс болса – пайдаланушының плейлисттері, рецензиялары және `users` жолы өшеді (бір `@Transaction`), сессия тазаланады → `login`.

Ағын:
1. Қолданба ашылады → сессия бар ма? Бар → `search`. Жоқ → `login`.
2. `login` → «Кіру» сәтті → `search`, артқа басқанда `login`-ге **қайтпайды** (`popUpTo(login) { inclusive = true }`).
3. `register` → «Аккаунт жасау» сәтті → бірден кіреді → `search` (сол сияқты стек тазаланады).
4. `search` → аккаунт белгішесі → `profile` → «Аккаунттан шығу» → диалог → «Шығу» → сессия өшеді → `login` (барлық стек тазаланады).

## 4. Мәтіндер (`strings.xml`-ге қосу)

```xml
<string name="auth_welcome">Қош келдіңіз</string>
<string name="auth_welcome_body">Плейлисттеріңіз бен рецензияларыңыз осы аккаунтта сақталады</string>
<string name="auth_email">Электрондық пошта</string>
<string name="auth_password">Құпия сөз</string>
<string name="auth_password_repeat">Құпия сөзді қайталаңыз</string>
<string name="auth_name">Атыңыз</string>
<string name="auth_password_hint">Кемінде 8 таңба</string>
<string name="auth_show_password">Құпия сөзді көрсету</string>
<string name="auth_hide_password">Құпия сөзді жасыру</string>
<string name="auth_login">Кіру</string>
<string name="auth_logging_in">Кіріп жатыр…</string>
<string name="auth_no_account">Аккаунтыңыз жоқ па?</string>
<string name="auth_register">Тіркелу</string>
<string name="auth_register_body">Аккаунт плейлисттер мен рецензияларды сізге ғана көрсету үшін керек</string>
<string name="auth_create_account">Аккаунт жасау</string>
<string name="auth_have_account">Аккаунтыңыз бар ма?</string>
<string name="auth_error_credentials">Пошта немесе құпия сөз қате. Қайта тексеріп көріңіз</string>
<string name="auth_error_email">Пошта форматы дұрыс емес, мысалы: aigerim@example.com</string>
<string name="auth_error_email_taken">Бұл пошта тіркелген. Кіру бетіне өтіңіз</string>
<string name="auth_error_password_short">Кемінде 8 таңба керек</string>
<string name="auth_error_password_mismatch">Құпия сөздер сәйкес емес</string>
<string name="auth_error_name_empty">Атыңызды жазыңыз</string>
<string name="profile_title">Профиль</string>
<string name="profile_playlists">Плейлисттер</string>
<string name="profile_reviews">Рецензиялар</string>
<string name="profile_logout">Аккаунттан шығу</string>
<string name="profile_logout_title">Аккаунттан шығасыз ба?</string>
<string name="profile_logout_body">Плейлисттер мен рецензиялар осы телефонда сақталып қалады. Қайта кірсеңіз, бәрі орнында болады.</string>
<string name="profile_logout_confirm">Шығу</string>
<string name="profile_stat_playlists">плейлист</string>
<string name="profile_stat_reviews">рецензия</string>
<string name="profile_group_account">Аккаунт</string>
<string name="profile_group_app">Қолданба</string>
<string name="profile_rename">Атын өзгерту</string>
<string name="profile_change_password">Құпия сөзді өзгерту</string>
<string name="profile_current_password">Қазіргі құпия сөз</string>
<string name="profile_new_password">Жаңа құпия сөз</string>
<string name="profile_new_password_repeat">Жаңа құпия сөзді қайталаңыз</string>
<string name="profile_save_password">Құпия сөзді сақтау</string>
<string name="auth_error_current_password">Қазіргі құпия сөз қате</string>
<string name="profile_theme">Тақырып</string>
<string name="profile_theme_system">Жүйе бойынша</string>
<string name="profile_theme_light">Ашық</string>
<string name="profile_theme_dark">Қараңғы</string>
<string name="profile_clear_cache">Кэшті тазалау</string>
<string name="profile_clear_cache_hint">Сақталған іздеу нәтижелері. Плейлисттер мен рецензиялар өшпейді</string>
<string name="profile_clear_cache_title">Кэшті тазалайсыз ба?</string>
<string name="profile_clear_cache_body">Сақталған іздеу нәтижелері мен альбом деректері өшеді. Интернет жоқ кезде бұрынғы іздеулер көрінбей қалады. Плейлисттер мен рецензиялар сақталады.</string>
<string name="profile_clear_cache_confirm">Тазалау</string>
<string name="profile_cache_cleared">Кэш тазаланды</string>
<string name="profile_about">Қолданба туралы</string>
<string name="profile_version">Нұсқа %1$s</string>
<string name="profile_delete_account">Аккаунтты өшіру</string>
<string name="profile_delete_account_hint">Плейлисттер мен рецензиялар да біржола өшеді</string>
<string name="profile_delete_account_title">Аккаунтты өшіресіз бе?</string>
<string name="profile_delete_account_body">Аккаунт, плейлисттер мен рецензиялар осы телефоннан біржола өшеді. Растау үшін құпия сөзді енгізіңіз.</string>
<string name="profile_delete_account_confirm">Өшіру</string>
<string name="about_description">iTunes каталогынан орындаушы мен альбомды іздеу, 30 секундтық превью тыңдау, жергілікті плейлисттер мен рецензиялар.</string>
<string name="about_data_source">Деректер көзі</string>
<string name="about_data_source_body">iTunes Search API. Мұқабалар мен превьюлер құқық иелеріне тиесілі</string>
<string name="about_source_code">Бастапқы код</string>
<string name="about_team">Команда</string>
<string name="about_team_body">4 адамдық студенттер тобы, курстық жоба</string>
```
«Бас тарту» мен «Артқа» жолдары жобада бар (`cancel`, `back`), қайталамаңыз: `grep -n "Бас тарту" app/src/main/res/values/strings.xml`.

## 5. Тексеру ережелері (валидация)

| Өріс | Ереже | Қате |
|---|---|---|
| Аты | `trim()` кейін бос емес, 40 таңбадан аспайды | `auth_error_name_empty` |
| Пошта | `trim().lowercase()`, `android.util.Patterns.EMAIL_ADDRESS` | `auth_error_email` |
| Құпия сөз | кемінде 8 таңба | `auth_error_password_short` |
| Қайталау | құпия сөзбен бірдей | `auth_error_password_mismatch` |
| Тіркелу | пошта бұрын тіркелмеген | `auth_error_email_taken` |
| Кіру | пошта мен хэш сәйкес | `auth_error_credentials` (қайсысы қате екенін **айтпаймыз**) |

- Қате пайдаланушы өрістен шыққанда немесе батырманы басқанда көрінеді, бірінші әріп терген сәтте емес.
- Барлық өріс дұрыс болмаса, батырма сөнген (`enabled = false`).
- Құпия сөз өрістері: `PasswordVisualTransformation`, `KeyboardType.Password`; пошта: `KeyboardType.Email`; «Келесі»/«Дайын» IME әрекеттері.

## 6. Дерекқор (Room) – 1 → 2 нұсқа

### 6.1 Жаңа кесте

```kotlin
@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,          // әрқашан trim().lowercase()
    val passwordHash: String,   // Base64
    val salt: String,           // Base64, әр пайдаланушыға бөлек
    val createdAt: Long
)
```

### 6.2 Бар кестелерге `userId`

- `PlaylistEntity`: `val userId: Long` қосу + `Index("userId")`.
- `ReviewEntity`: негізгі кілт `primaryKeys = ["userId", "albumId"]` болады (бір альбомға әр адамның өз рецензиясы).
- Барлық DAO сұраныстарына `WHERE userId = :userId` қосылады; `PlaylistWithCount`, `observePlaylistCovers` да.
- `playlist_tracks` өзгермейді (плейлист арқылы байланысқан).

### 6.3 Миграция (`AppDatabase`: `version = 2`, `.addMigrations(MIGRATION_1_2)`)

```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            name TEXT NOT NULL, email TEXT NOT NULL,
            passwordHash TEXT NOT NULL, salt TEXT NOT NULL, createdAt INTEGER NOT NULL)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_email ON users(email)")

        // Ескі плейлисттер «иесіз» (userId = 0): бірінші тіркелген адамға беріледі
        db.execSQL("ALTER TABLE playlists ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_playlists_userId ON playlists(userId)")

        // reviews: негізгі кілт өзгереді, сондықтан кестені қайта жасаймыз
        db.execSQL("""CREATE TABLE reviews_new (
            userId INTEGER NOT NULL, albumId INTEGER NOT NULL,
            albumName TEXT NOT NULL, artistName TEXT NOT NULL, artworkUrl TEXT,
            rating INTEGER NOT NULL, text TEXT NOT NULL, updatedAt INTEGER NOT NULL,
            PRIMARY KEY(userId, albumId))""")
        db.execSQL("""INSERT INTO reviews_new SELECT 0, albumId, albumName, artistName,
            artworkUrl, rating, text, updatedAt FROM reviews""")
        db.execSQL("DROP TABLE reviews")
        db.execSQL("ALTER TABLE reviews_new RENAME TO reviews")
    }
}
```
- Тіркелу сәтті болғанда: `UPDATE playlists SET userId = :newId WHERE userId = 0` және reviews-ке де сол (ескі деректер жоғалмайды).
- `exportSchema = true` және `app/build.gradle.kts`-те `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` – схема репода сақталады.
- **`fallbackToDestructiveMigration()` қолданбаңыз**: ол пайдаланушының деректерін өшіреді.

## 7. Құпия сөзді хэштеу (жаңа кітапхана жоқ)

`data/auth/PasswordHasher.kt`:
- `SecureRandom` арқылы 16 байт salt.
- `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")`, `PBEKeySpec(password, salt, 120_000, 256)`.
- Нәтиже мен salt `Base64.NO_WRAP`.
- Тексергенде `MessageDigest.isEqual(...)` (уақыт бойынша тұрақты салыстыру).
- Хэштеу ауыр: `withContext(Dispatchers.Default)`.
- Құпия сөзді **логқа жазбау**, `String`-ті ұзақ сақтамау.

## 8. Сессия

`data/auth/SessionStore.kt`: `SharedPreferences` (`"session"`), ішінде тек `userId: Long` (құпия сөз емес).
- `val currentUserId: StateFlow<Long?>`.
- `login(id)`, `logout()`.

## 9. Қабаттар

```
data/auth/PasswordHasher.kt
data/auth/SessionStore.kt
data/local/dao/UserDao.kt          insert, findByEmail, observeById, updateName, updatePassword, deleteUserWithData (@Transaction)
data/repository/AuthRepository.kt  register(name, email, password): AuthResult, login(...), logout(), currentUser: Flow<User?>
domain/model/User.kt               id, name, email (хэш UI-ға шықпайды)
ui/auth/LoginScreen.kt + LoginViewModel.kt
ui/auth/RegisterScreen.kt + RegisterViewModel.kt
ui/auth/AuthValidation.kt          таза функциялар (тестке оңай)
ui/profile/ProfileScreen.kt + ProfileViewModel.kt (диалогтар осында)
ui/profile/ChangePasswordScreen.kt
ui/profile/AboutScreen.kt
```
- `AuthResult`: `sealed interface { Success(user), EmailTaken, InvalidCredentials }`.
- UiState: `data class LoginUiState(email, password, emailError: Int?, passwordError: Int?, isLoading, canSubmit)`. Қате – `@StringRes Int`, мәтін емес.
- `PlaylistRepository` мен `ReviewRepository` `SessionStore.currentUserId`-ді `flatMapLatest` арқылы оқиды: пайдаланушы ауысса, тізім өзі жаңарады.
- `AppContainer`-ге: `sessionStore`, `authRepository`.

## 10. UI талаптары (DESIGN.md)

- Өрістер: `OutlinedTextField`, толық ен, арасы `Spacing.s`.
- Батырма: `Button`, толық ен, биіктігі `Spacing.iconLarge` (48 dp).
- Иконка: `R.mipmap.ic_launcher` 64 dp, бұрыш радиусы 16 dp.
- Мазмұн `widthIn(max = Spacing.contentMaxWidth)` (планшетте ортада).
- `imePadding()` және `verticalScroll`: пернетақта өрістерді жаппасын.
- Жүктелу кезінде батырма сөнеді, мәтіні «Кіріп жатыр…», екі рет басылмайды.
- Көз белгішесінің `contentDescription` – `auth_show_password` / `auth_hide_password`.
- Қараңғы темада да тексеру.

## 11. Тесттер (JUnit, `src/test`)

- `AuthValidationTest`: дұрыс/қате пошта, 7 және 8 таңба, сәйкес емес құпия сөз, бос ат.
- `PasswordHasherTest`: бір құпия сөз → екі түрлі salt → екі түрлі хэш; дұрысы `true`, қатесі `false`.
- `LoginViewModelTest` (`FakeAuthRepository`, `MainDispatcherRule` бар): сәтті кіру → `Success`; қате → `auth_error_credentials`; жүктелу кезінде `isLoading = true`.
- `src/androidTest`: миграция тесті (`MigrationTestHelper`) – 1-нұсқадағы рецензия 2-нұсқада `userId = 0` болып сақталады.
- `./gradlew test` – бәрі жасыл.

## 12. Дайын болды деген белгі

- [ ] Жаңа орнатылған қолданба `login` бетін ашады.
- [ ] Тіркелу → іздеу; қолданбаны жауып ашқанда қайта кірудің керегі жоқ.
- [ ] Екі аккаунт: біріншісінің плейлисті екіншісінде көрінбейді.
- [ ] Ескі нұсқадан жаңартқанда (1 → 2) плейлисттер мен рецензиялар жоғалмайды.
- [ ] Шығу → `login`, «Артқа» іздеуге қайтармайды.
- [ ] Профильдегі 7 әрекеттің бәрі жұмыс істейді; тақырып қолданбаны қайта ашқанда сақталады.
- [ ] Аккаунтты өшіргенде басқа аккаунттың деректері қалады.
- [ ] Ұшақ режимінде тіркелу мен кіру жұмыс істейді.
- [ ] Барлық мәтін `strings.xml`-де, қазақша.
- [ ] `./gradlew test assembleDebug` сәтті өтеді.

## 13. Кім не істейді (ұсыныс)

| Бөлім | Кім |
|---|---|
| 6–9: Room, миграция, хэш, сессия, репозиторий + тесттер | 2-қатысушы (деректер) |
| 3, 4, 10: экрандар, ViewModel, навигация | 1-қатысушы (UI/UX) немесе 3-қатысушы |
| 11, 12: тексеру, миграция тесті, скриншоттар | 3-қатысушы (QA) |
| README мен PDF-ке «Авторизация» бөлімі | 4-қатысушы |

Алдымен деректер бөлігі бітуі керек (экрандар `AuthRepository`-ге тәуелді). Параллель жұмыс үшін UI жасайтын адам `FakeAuthRepository`-мен бастай алады.
