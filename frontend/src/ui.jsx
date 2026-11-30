import { useEffect, useRef } from "react";

export function Mark() {
  return (
    <span className="brand" dir="ltr">
      <i aria-hidden="true">
        <b />
        <b />
        <b />
      </i>
      LuzCal<span className="brand-dot">.</span>
    </span>
  );
}
export function Language({ lang, setLang }) {
  return (
    <button
      className="language"
      onClick={() => setLang(lang === "en" ? "he" : "en")}
      lang={lang === "en" ? "he" : "en"}
    >
      <span aria-hidden="true">◎</span> {lang === "en" ? "עברית" : "English"}
    </button>
  );
}
export function Modal({ title, onClose, children, closeLabel }) {
  const ref = useRef(null);
  useEffect(() => {
    const d = ref.current;
    d.showModal();
    return () => d.close();
  }, []);
  return (
    <dialog
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
    >
      <div className="modal-head">
        <h2>{title}</h2>
        <button aria-label={closeLabel} className="icon" onClick={onClose}>
          ×
        </button>
      </div>
      {children}
    </dialog>
  );
}
export function Icon({ name }) {
  const paths = {
    calendar: "M4 6h16v15H4z M4 10h16 M8 3v5 M16 3v5 M8 14h3 M13 17h3",
    person: "M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M4 21v-2a8 8 0 0 1 16 0v2",
    team: "M14 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M2 21v-2a8 8 0 0 1 16 0v2 M17 5a4 4 0 0 1 0 7 M19 15a6 6 0 0 1 3 5",
    inbox: "M3 16l3-11h12l3 11v4H3z M3 15h5l2 3h4l2-3h5",
    swap: "M3 8h17l-4-4 M21 16H4l4 4",
    pin: "M19 9c0 5-7 12-7 12S5 14 5 9a7 7 0 1 1 14 0 M14 9a2 2 0 1 1-4 0 2 2 0 0 1 4 0",
    clock: "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0 M12 6v6l4 2",
    logout: "M10 4H4v16h6 M9 12h12l-4-4 M17 16l4-4",
  };
  return (
    <svg
      aria-hidden="true"
      width="19"
      height="19"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d={paths[name]} />
    </svg>
  );
}
