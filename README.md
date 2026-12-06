# RevonMC 2.0.0

Paper **1.21.x / 26.x** — Java 21+ — خفيف على المعالج والرامات (بدون مهام متكررة).

## البناء
`mvn clean package` → `target/RevonMC.jar` → ضعه في `plugins/` (أو من GitHub Actions: تبويب Actions ← Artifacts).

## الأوامر
| الأمر | الصلاحية | الوظيفة |
|---|---|---|
| `/ta <نص>` | `revon.ta` | عنوان ذهبي **ʀᴇᴠᴏɴ ᴍᴄ** + النص لكل اللاعبين مع صوت XP |
| `/offpl` `/offplugin` · `/onpl` `/onplugin` | `revon.plugins` | إخفاء/إظهار رد `/pl` (غير المصرح لهم يظهر لهم رسالة المنع) |
| `/setspwan` · `/spwan` | `revon.spawn.set` · `revon.spawn.use` | حفظ السبون / الانتقال إليه بعد 5 ثواني مع صوت XP |
| `/antispam on/off` | `revon.antispam` | فاصل 3 ثواني + منع تكرار نفس الرسالة أكثر من 3 مرات |
| `/fly` `/heal` `/feed` `/gm` | `revon.fly` `.heal` `.feed` `.gm` | (على غيرك: `revon.others`) |
| `/vanish` `/v` | `revon.vanish` | اختفاء كامل (`revon.vanish.see` يرى المختفين) |
| `/clearchat` | `revon.clearchat` | مسح الشات (`revon.clearchat.bypass` يتخطى) |
| `/broadcast` `/bc` | `revon.broadcast` | إعلان للسيرفر |
| `/ping` `/rules` `/discord` `/dis` | الكل | بنق، القوانين، رابط الديسكورد |
| `/tpall` | `revon.tpall` | نقل الجميع إليك |
| `/sethome` `/home` `/delhome` `/homes` | `revon.home.set/use/delete/list` | البيوت (الحد 3، `revon.homes.unlimited` بلا حد) |
| `/antiop on/off/status/whitelist` | الوايت ليست فقط | من يكتب `/op` أو `/deop` وهو خارج الوايت ليست → **kick** + تقرير ديسكورد |
| `/anticmd on/off/status/whitelist/add/remove/list` | الوايت ليست فقط | من يكتب أمراً محمياً (`//cut` `//air` `/kill` `/killall` `/ta`) → **kick** + تقرير ديسكورد |
| `/revon reload` · `/revon webhooktest` | `revon.admin` | إعادة تحميل الملفات / اختبار الويب هوك |
| أوامرك من `custom-commands.yml` | `revon.cmd.<اسم>` | مثل `/keyall name` (يتخطى الـ cooldown: `revon.cmd.bypass`) |

صلاحيات أخرى: `revon.protection.notify` (تنبيه الستاف بالطرد)، `revon.v.cmd` (**كل أمر يكتبه صاحبها يُرسل لديسكورد** بشكل `name: /cmd`، افتراضها false)، `revon.*` (كل شيء ما عدا `revon.v.cmd`).

## الملفات (plugins/RevonMC)
`config.yml` عام · `ta.yml` · `spawn.yml` · `antispam.yml` · `antiop.yml` · `anticmd.yml` · `discord.yml` · `webhook.yml` · `joinquit.yml` (دخول/خروج/قتل) · `custom-commands.yml` · البيانات: `data.yml` `homes-data.yml`

بعد أي تعديل: `/revon reload`. عند تحديث البلوقن تُضاف الإعدادات الجديدة للملفات تلقائياً (القيم الموجودة لا تتغير).
