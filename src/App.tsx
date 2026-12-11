/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

export default function App() {
  return (
    <main
      dir="rtl"
      className="min-h-screen bg-[#071526] text-[#F6F0E4] flex items-center justify-center p-8"
    >
      <div className="max-w-3xl w-full bg-[#0B1C30] border border-[#D8B56D]/30 rounded-2xl p-8 space-y-6">
        <div className="space-y-2">
          <p className="text-sm text-[#D8B56D]">com.noorwarahma.tv · Android TV / Google TV (Min SDK 26)</p>
          <h1 className="text-3xl font-bold text-[#E9D39D]">نور ورحمة TV — NOOR WA RAHMA TV</h1>
          <p className="text-[#B8C4D2] leading-relaxed">
            تم إنشاء مشروع Android TV الأصلي بالكامل بلغة Kotlin وJetpack Compose في جذر المستودع،
            مع إعداد GitHub Actions لبناء ملف التثبيت الحقيقي APK تلقائياً لشاشات TCL وAndroid TV.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
          <div className="bg-[#173957]/40 border border-[#D8B56D]/20 rounded-xl p-4 space-y-1">
            <div className="font-semibold text-[#E9D39D]">بناء APK عبر GitHub Actions</div>
            <div className="text-[#B8C4D2]">.github/workflows/build-tv-apk.yml</div>
          </div>
          <div className="bg-[#173957]/40 border border-[#D8B56D]/20 rounded-xl p-4 space-y-1">
            <div className="font-semibold text-[#E9D39D]">بيانات المصحف والأذان المدمجة</div>
            <div className="text-[#B8C4D2]">114 سورة · 6236 آية · 3 تسجيلات أذان محلية</div>
          </div>
        </div>

        <p className="text-xs text-[#B8C4D2]">
          راجع ملف README.md في جذر المشروع لمعرفة خطوات التوقيع الآمن وتثبيت ملف APK على تلفاز TCL عبر USB أو ADB.
        </p>
      </div>
    </main>
  );
}
