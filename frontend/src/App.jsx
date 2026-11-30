import { useState, useEffect, useCallback, useRef } from "react";
import Auth from "./Auth";
import Planner from "./Planner";
import { api } from "./api";
import { Mark } from "./ui";
import "./App.css";

const cache = "luzcal.workspace.v1";
function stored() {
  try {
    return JSON.parse(localStorage.getItem(cache));
  } catch {
    return null;
  }
}
export default function App() {
  const [lang, setLang] = useState(
    () => localStorage.getItem("luzcal.lang") || "en",
  );
  const [data, setData] = useState(null),
    [ready, setReady] = useState(false),
    [offline, setOffline] = useState(false);
  const [error, report] = useState(""),
    [busy, setBusy] = useState(false);
  const generation = useRef(0),
    working = useRef(false);
  const t = (en, he) => (lang === "he" ? he : en);
  useEffect(() => {
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === "he" ? "rtl" : "ltr";
    localStorage.setItem("luzcal.lang", lang);
  }, [lang]);
  const refresh = useCallback(async () => {
    const seq = ++generation.current;
    try {
      const view = await api("/workspace");
      if (seq !== generation.current) return;
      setData(view);
      setOffline(false);
      try {
        localStorage.setItem(cache, JSON.stringify(view));
      } catch {
        /* Storage can be unavailable in private browsing. */
      }
    } catch (err) {
      if (seq !== generation.current) return;
      if (err.status === 401) {
        localStorage.removeItem(cache);
        setData(null);
        setOffline(false);
      } else {
        setOffline(true);
        setData(stored());
      }
    } finally {
      if (seq === generation.current) setReady(true);
    }
  }, []);
  const signedIn = !!data;
  useEffect(() => {
    const initial = setTimeout(refresh, 0);
    const online = () => {
      if (!working.current) refresh();
    };
    const lost = () => setOffline(true);
    const timer = setInterval(() => {
      if ((signedIn || !navigator.onLine) && !working.current) refresh();
    }, 8000);
    window.addEventListener("online", online);
    window.addEventListener("offline", lost);
    return () => {
      clearTimeout(initial);
      clearInterval(timer);
      window.removeEventListener("online", online);
      window.removeEventListener("offline", lost);
    };
  }, [refresh, signedIn]);
  async function mutate(path, method = "POST", body) {
    if (working.current || offline) return false;
    working.current = true;
    ++generation.current;
    report("");
    setBusy(true);
    try {
      const result = await api(path, method, body);
      if (path === "/auth/logout") {
        localStorage.removeItem(cache);
        setData(null);
      } else await refresh();
      return result ?? true;
    } catch (err) {
      report(err.message);
      if (err.status === 401 || err.status === 409) await refresh();
      return false;
    } finally {
      working.current = false;
      setBusy(false);
    }
  }
  const messages = {
    "Incorrect sign-in details": "פרטי הכניסה שגויים",
    "Sign in again": "יש להיכנס שוב",
    "This username or email is already in use":
      "שם המשתמש או הדוא״ל כבר בשימוש",
    "Invalid invitation": "ההזמנה אינה תקינה",
    "Permission denied": "אין הרשאה לפעולה",
    "Swap already handled or expired": "בקשת ההחלפה כבר טופלה או שפג תוקפה",
    "Schedule changed. Reopen the item.": "הלוח השתנה. יש לפתוח את הפריט מחדש.",
    "Swaps close one hour before start": "בקשות החלפה נסגרות שעה לפני ההתחלה",
  };
  const errorText =
    lang === "he" && error
      ? messages[error] || "הפעולה נכשלה. בדקו את הפרטים ונסו שוב."
      : error;
  const props = { t, lang, setLang, busy, offline, report, errorText };
  return (
    <>
      {!ready ? (
        <div className="loading">
          <Mark />
        </div>
      ) : data ? (
        <Planner key={data.user.id} {...props} data={data} mutate={mutate} />
      ) : (
        <Auth {...props} onSuccess={refresh} setBusy={setBusy} />
      )}
      {offline && (
        <div className="connection" role="status">
          {data
            ? t(
                "Offline · Showing your last saved schedule",
                "אין חיבור · מוצג הלו״ז האחרון שנשמר",
              )
            : t(
                "Cannot reach the server. Check your connection.",
                "אין חיבור לשרת. יש לבדוק את החיבור.",
              )}
        </div>
      )}
      {error && (
        <div className="alert" role="alert">
          {lang === "he"
            ? messages[error] || "הפעולה נכשלה. בדקו את הפרטים ונסו שוב."
            : error}
          <button onClick={() => report("")} aria-label={t("Dismiss", "סגירה")}>
            ×
          </button>
        </div>
      )}
    </>
  );
}
