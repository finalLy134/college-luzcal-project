import { useEffect, useEffectEvent, useRef, useState } from "react";

export default function BrowserAlerts({
  userId,
  notices,
  visible,
  t,
  noticeBody,
}) {
  const key = "luzcal.alerts." + userId;
  const supported = window.isSecureContext && "Notification" in window;
  const [enabled, setEnabled] = useState(
    () => localStorage.getItem(key) === "on",
  );
  const [denied, setDenied] = useState(false);
  const newest = useRef(notices[0]?.id ?? 0);
  const show = useEffectEvent(async (notice) => {
    const options = {
      body: noticeBody(notice.message),
      tag: "luzcal-" + userId + "-" + notice.id,
    };
    const worker = await navigator.serviceWorker?.getRegistration();
    if (worker?.active) await worker.showNotification(notice.title, options);
    else new Notification(notice.title, options);
  });
  useEffect(() => {
    const fresh = notices.filter((n) => n.id > newest.current && !n.read);
    newest.current = Math.max(newest.current, notices[0]?.id ?? 0);
    if (enabled && supported && Notification.permission === "granted") {
      for (const notice of fresh.reverse())
        show(notice).catch(() => {
          /* The in-app inbox retains every notice. */
        });
    }
  }, [notices, enabled, supported]);
  async function toggle() {
    if (enabled) {
      localStorage.removeItem(key);
      setEnabled(false);
      return;
    }
    try {
      if ((await Notification.requestPermission()) === "granted") {
        localStorage.setItem(key, "on");
        setDenied(false);
        setEnabled(true);
      } else setDenied(true);
    } catch {
      setDenied(true);
    }
  }
  if (!visible || !supported) return null;
  return (
    <div className="browser-alerts">
      <button onClick={toggle} aria-pressed={enabled}>
        {enabled
          ? t("Turn off browser alerts", "כיבוי התראות דפדפן")
          : t("Enable browser alerts", "הפעלת התראות דפדפן")}
      </button>
      <small>
        {denied
          ? t(
              "Allow notifications in your browser settings.",
              "יש לאפשר התראות בהגדרות הדפדפן.",
            )
          : t(
              "For new activity while LuzCal is open.",
              "עבור פעילות חדשה בזמן שהיישום פתוח.",
            )}
      </small>
    </div>
  );
}
