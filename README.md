<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/27a725a8-22b1-4046-8d0b-16ec8df18380

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.


## Automated Debug Build

GitHub Actions builds the debug APK on pushes, pull requests, and manual runs. The workflow installs JDK 21 and Gradle 9.3.1, installs the Android 16 QPR2 SDK required by this project, runs unit tests and APK assembly as separate steps, and uploads the APK as a workflow artifact. A Gradle profile report is also uploaded to show task-level build timings.

### Persistent debug signing key (required for CI)

All CI debug APKs must use the same keystore. This preserves Android's signing identity so a later APK can be installed as an update without uninstalling the previous version or clearing its Room data.

Create a dedicated debug keystore once (do not regenerate it for later builds):

```bash
keytool -genkeypair -v -keystore reading-challenge-debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Reading Challenge Debug,O=Reading Challenge,C=US"
```

Encode the keystore as one line and add the result as the repository Actions secret named `DEBUG_KEYSTORE_BASE64`:

```bash
base64 reading-challenge-debug.keystore | tr -d '\\n'
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret**. Save the Base64 output as `DEBUG_KEYSTORE_BASE64`. Never commit the keystore or paste its contents into source files or chat. The CI workflow validates the secret, writes the keystore only to the ephemeral runner's temporary directory, and deletes it when the runner is discarded. The debug keystore uses the Android debug alias and password shown in the command above.

If the secret is missing or invalid, the workflow stops with a clear error rather than silently generating a new signing identity. The first install made with this persistent key may require uninstalling an older APK that was signed with a temporary, unrecoverable key; uninstalling can erase that older installation's local data. After the persistent-key APK is installed, future updates signed with the same key can retain app data.

The story library supports locally saved custom stories. Add a title and vocalized Arabic text, select a reading difficulty and learning focus, and the story remains available offline. Custom stories are stored in Room; the database migration preserves existing student profiles and reading history.

## Reader settings and assessment

Reading preferences are centralized in the **Settings** tab rather than repeated on each story or inside the reading screen. The tab controls the default reading duration, word numbering, reading text size, speech-recognition mode, offline preference, and live word coloring. Preferences are stored locally and applied to subsequent reading sessions.

The reading report separates **word-reading errors** (different or skipped base letters/words) from **minor tashkeel notes** (the base word was read correctly, but supplied vocalization differs). Minor tashkeel notes do not reduce lexical reading accuracy or correct-word WPM, but remain visible in the report and are persisted for progress review.

Android speech recognition commonly returns Arabic text without short-vowel marks. In that case the app does not claim to have verified fatHa, damma, kasra, shadda, or tanween from audio alone; tashkeel notes require a vocalized transcript or a manual review. Live word matching is debounced and computed off the UI thread, and the speech recognizer is reused between result chunks to reduce interruptions.

## Child-safe vocabulary, balloon settings, and word mastery

- The child-facing vocabulary is curated for age-appropriate reading; the rocket term was removed from the story and balloon word bank.
- Balloon words use a bold, high-contrast panel and larger adjustable type. Balloon font family and size are stored locally.
- Balloon level, challenge density, rise speed, duration, word category, and typography are configured from the central **Settings** tab. The game setup screen only summarizes the selected configuration and starts the round.
- Words missed in story-reading assessments and balloon rounds are saved per student in Room and ranked by how often they were missed. The **Word Training** destination presents the highest-priority word first.
- A word requires three consecutive correct spoken readings before it is marked mastered and the learner can advance. Speech recognition must be available and microphone permission granted for this voice-based practice.
- The first-launch profile prompt asks for the young reader's name. It updates the existing placeholder profile rather than replacing it, preserving the profile's existing progress and history.
- Tashkeel assessment has two modes: **High accuracy** (default) distinguishes harakah, shaddah, and tanween notes when the transcript contains vocalization or when manually reviewed; **Base-word only** ignores short-vowel differences when the base word is read correctly. Automatic speech recognition often omits short vowels, so it cannot independently verify them in an unvocalized transcript.
- The app navigation separates the Story Library, Competition, Balloon Game, Word Training, Achievements, and Settings. The Library is the management workspace for user-added stories: create, edit, and delete; Competition remains the separate reading challenge.

## إدارة المكتبة وقاموس البالونات

- المكتبة مساحة لإدارة القصص المضافة: إنشاء قصة، تعديل عنوانها ونصها ومستواها ومسارها التعليمي، وحذفها بعد التأكيد. القصص الأصلية المضمنة لا تظهر ضمن قائمة الإدارة ولا يمكن حذفها.
- قاموس البالونات محفوظ محلياً في Room ويمكن إضافة الكلمات وتعديلها وحذفها أو تعطيل ظهورها مؤقتاً. يمنع التطبيق التكرار بعد تطبيع الكلمة، ويحافظ على كلمة نشطة واحدة على الأقل حتى لا تصبح الجولة بلا مفردات.
- تُحمّل اللعبة الكلمات النشطة من القاموس، وتطبق فلاتر التصنيف ومستوى الصعوبة. أضيفت مفردات تحدٍّ عربية متقدمة مثل المثابرة والاستكشاف والمسؤولية والمبادرة.
- يحتفظ عرض البالونات بلوحة النص عالية التباين وتدرجات الألوان الستة، ويعرض زهرة ونجمة واحتفالاً عند القراءة الصحيحة. في ملخص الجولة يمكن الضغط على كل كلمة فائتة لسماع نطقها، أو فتح تدريب الكلمات.
- تمت إضافة ترحيل Room من الإصدار 5 إلى 6 لإنشاء جدول قاموس الكلمات دون حذف بيانات المستخدم السابقة.
