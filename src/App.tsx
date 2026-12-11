/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

export default function App() {
  return (
    <main
      dir="rtl"
      className="min-h-screen bg-[#051611] text-[#F6F0E4] flex items-center justify-center p-8"
    >
      <div className="max-w-3xl w-full bg-[#071E17] border border-[#D4AF63]/35 rounded-2xl p-8 space-y-6">
        <div className="space-y-2">
          <p className="text-sm text-[#D4AF63]">com.noorwarahma.tv · Android TV / Google TV (Min SDK 26)</p>
          <h1 className="text-3xl font-bold text-[#E9D39D]">نور ورحمة TV — NOOR WA RAHMA TV</h1>
          <p className="text-[#9DB5A8] leading-relaxed">
            مشروع Android TV أصلي بالكامل بلغة Kotlin وJetpack Compose بالهوية الزمردية والذهبية المعتمدة،
            مع مصحف المدينة المنورة الكامل (604 صفحات بخط مجمع الملك فهد الحفص العثماني) والتفسير الميسر والترجمة الإنجليزية دون إنترنت.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
          <div className="bg-[#0B271F] border border-[#D4AF63]/25 rounded-xl p-4 space-y-1">
            <div className="font-semibold text-[#E9D39D]">بناء APK عبر GitHub Actions</div>
            <div className="text-[#9DB5A8]">.github/workflows/build-tv-apk.yml</div>
          </div>
          <div className="bg-[#0B271F] border border-[#D4AF63]/25 rounded-xl p-4 space-y-1">
            <div className="font-semibold text-[#E9D39D]">بيانات المصحف والأذان المدمجة</div>
            <div className="text-[#9DB5A8]">114 سورة · 6236 آية · 604 صفحات · التفسير الميسر · 3 تسجيلات أذان</div>
          </div>
        </div>

        <p className="text-xs text-[#9DB5A8]">
          راجع ملف README.md في جذر المشروع لمعرفة خطوات التوقيع الآمن وتثبيت ملف APK على تلفاز TCL عبر USB أو ADB.
        </p>
      </div>
    </main>
  );
}
