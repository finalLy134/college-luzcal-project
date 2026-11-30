import { useState, useEffect } from "react";
import { api } from "./api";
import { Mark, Language } from "./ui";
export default function Auth({
  t,
  lang,
  setLang,
  onSuccess,
  report,
  busy,
  setBusy,
}) {
  const [google, setGoogle] = useState(false);
  useEffect(() => {
    api("/auth/options")
      .then((options) => setGoogle(options.google))
      .catch(() => {});
  }, []);
  const [register, setRegister] = useState(false);
  const [registered, setRegistered] = useState(false);
  async function submit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.target));
    setBusy(true);
    report("");
    try {
      if (register) {
        await api("/auth/register", "POST", data);
        setRegistered(true);
      }
      await api("/auth/login", "POST", {
        identifier: data.identifier || data.username,
        password: data.password,
      });
      await onSuccess();
    } catch (err) {
      report(err.message);
    } finally {
      setBusy(false);
    }
  }
  const fields = register
    ? [
        ["firstName", t("First name", "שם פרטי")],
        ["lastName", t("Last name", "שם משפחה")],
        ["username", t("Username", "שם משתמש")],
        ["email", t("Email", "דוא״ל"), "email"],
      ]
    : [["identifier", t("Email or username", "דוא״ל או שם משתמש")]];
  return (
    <div className="auth-shell">
      <header>
        <Mark />
        <Language {...{ lang, setLang }} />
      </header>
      <main className="auth-main">
        <section className="auth-form">
          <h1>
            {register
              ? t("Create an account", "יצירת חשבון")
              : t("Sign in to LuzCal", "כניסה ל־LuzCal")}
          </h1>
          <form onSubmit={submit} key={String(register)}>
            <div className="form-grid">
              {fields.map(([key, label, type]) => (
                <label
                  className={
                    key === "firstName" || key === "lastName" ? "" : "wide"
                  }
                  key={key}
                >
                  {label}
                  <input
                    name={key}
                    type={type || "text"}
                    autoComplete={
                      {
                        firstName: "given-name",
                        lastName: "family-name",
                        username: "username",
                        email: "email",
                        identifier: "username",
                      }[key]
                    }
                    minLength={key === "username" ? 3 : 1}
                    maxLength={
                      key === "email" || key === "identifier" ? 254 : 50
                    }
                    required
                  />
                </label>
              ))}
            </div>
            <label>
              {t("Password", "סיסמה")}
              <input
                name="password"
                type="password"
                autoComplete={register ? "new-password" : "current-password"}
                minLength={register ? 8 : 1}
                required
              />
            </label>
            <button className="primary full" disabled={busy}>
              {register
                ? t("Create account", "יצירת חשבון")
                : t("Sign in", "כניסה")}
            </button>
          </form>
          {google && (
            <a className="google-link" href="/oauth2/authorization/google">
              {t("Continue with Google", "המשך עם Google")}
            </a>
          )}
          {new URLSearchParams(location.search).get("signin") === "failed" && (
            <p role="alert">
              {t(
                "Google sign-in failed. Try your registered sign-in method.",
                "הכניסה עם Google נכשלה. נסו להיכנס בשיטת ההרשמה המקורית.",
              )}
            </p>
          )}
          <p className="signup">
            {register
              ? t("Already have an account?", "כבר יש לך חשבון?")
              : t("New to LuzCal?", "פעם ראשונה ב־LuzCal?")}{" "}
            <button
              className="text"
              onClick={() => {
                setRegister(!register);
                report("");
              }}
            >
              {register
                ? t("Sign in", "כניסה")
                : t("Create an account", "יצירת חשבון")}
            </button>
          </p>
          {registered && <small>{t("Account created.", "החשבון נוצר.")}</small>}
        </section>

      </main>
    </div>
  );
}
