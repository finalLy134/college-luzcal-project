import { useState } from "react";
import { Mark, Language, Modal, Icon } from "./ui";
import {
  plus,
  weekOf,
  dateKey,
  typeName,
  roleName,
  statusName,
} from "./calendar";
import ItemForm from "./ItemForm";
import BrowserAlerts from "./BrowserAlerts";

export default function Planner({
  data,
  mutate,
  lang,
  setLang,
  t,
  busy,
  offline,
  errorText,
}) {
  const { teams, user, items, members, swaps, notices } = data;
  const invite = new URLSearchParams(location.search).get("join") || "";
  const [selected, setSelected] = useState(null),
    [page, setPage] = useState("calendar");
  const [date, setDate] = useState(new Date()),
    [onlyDay, setOnlyDay] = useState(false);
  const [dialog, setDialog] = useState({
      kind: invite ? "join" : "",
      teamId: null,
    }),
    [active, setActive] = useState(null),
    [copied, setCopied] = useState(false);
  const [departure, setDeparture] = useState(null);
  const team = teams.find((g) => g.id === selected) || teams[0],
    people = members.filter((m) => m.team === team?.id);
  const modal =
    dialog.teamId == null || dialog.teamId === team?.id ? dialog.kind : "";
  function setModal(kind) {
    setDialog({
      kind,
      teamId: ["", "join", "create"].includes(kind) ? null : team?.id,
    });
  }
  const self = people.find((p) => p.user === user.id),
    owner = team?.role === "OWNER",
    edit = team && team.role !== "VIEWER",
    locked = busy || offline;
  const all = items.filter((i) => i.team === team?.id),
    mine = (i) => i.seats.find((s) => s.member === self?.id);
  const personal = all.filter(mine),
    next = personal.find((i) => new Date(i.endAt || i.startAt) > new Date());
  const week = weekOf(date),
    days = Array.from({ length: 7 }, (_, n) => plus(week, n));
  const shown = (page === "person" ? personal : all).filter((i) => {
    const from = onlyDay ? new Date(dateKey(date) + "T00:00") : week,
      until = plus(from, onlyDay ? 1 : 7);
    return (
      new Date(i.startAt) < until &&
      (i.endAt ? new Date(i.endAt) > from : new Date(i.startAt) >= from)
    );
  });
  const loc = lang === "en" ? "en-GB" : "he-IL",
    fmt = (d, opts) => new Date(d).toLocaleDateString(loc, opts);
  const clock = (d) =>
    new Date(d).toLocaleTimeString(loc, {
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
    });
  const item = all.find((i) => i.id === active),
    seat = item && mine(item),
    offers = swaps.filter((s) =>
      all.some((i) => i.seats.some((a) => a.id === s.assignment)),
    );
  function swapReason(i) {
    if (offline)
      return t(
        "Reconnect to request a swap.",
        "יש להתחבר לרשת כדי לבקש החלפה.",
      );
    const assignment = mine(i);
    if (!assignment)
      return t(
        "Only assigned members can request coverage.",
        "רק מי ששובץ לפריט יכול לבקש החלפה.",
      );
    if (offers.some((o) => o.assignment === assignment.id))
      return t(
        "Your request is on the swap board.",
        "בקשת ההחלפה שלך מופיעה בלוח ההחלפות.",
      );
    if (new Date(i.startAt).getTime() <= new Date().getTime() + 3600000)
      return t(
        "Requests close one hour before the start.",
        "בקשות החלפה נסגרות שעה לפני ההתחלה.",
      );
    return "";
  }
  const eligible = personal.filter((i) => !swapReason(i));
  async function requestSwap(i) {
    if (
      (await act(teamPath + "/assignments/" + mine(i).id + "/swap")) !== false
    )
      setPage("swap");
  }
  function openDeparture(member) {
    setDeparture({ teamId: team.id, memberId: member.id });
    setModal(member.id === self.id ? "leave" : "remove");
  }
  const departing =
    departure?.teamId === team?.id &&
    people.find((p) => p.id === departure?.memberId);
  const teamPath = "/teams/" + team?.id,
    names = {
      calendar: t("Team schedule", "לו״ז הצוות"),
      person: t("My schedule", "הלו״ז שלי"),
      swap: t("Swap board", "לוח החלפות"),
      team: t("Members", "חברי צוות"),
      inbox: t("Inbox", "התראות"),
    };
  const choose = (id) => {
    setSelected(id);
    setPage("calendar");
    setOnlyDay(false);
    setDate(new Date());
    setModal("");
  };
  const detail = (i) => {
    setActive(i.id);
    setModal("detail");
  };
  const close = () => {
    if (!busy) {
      setModal("");
      setCopied(false);
    }
  };
  async function act(path, method, body) {
    const result = await mutate(path, method, body);
    if (result !== false) close();
    return result;
  }
  const input = (e) => Object.fromEntries(new FormData(e.currentTarget));
  const titleMap = {
    leave: t("Leave team?", "לעזוב את הצוות?"),
    remove: t("Remove member?", "להסיר חבר צוות?"),
    request: t("Request swap", "בקשת החלפה"),
    new: t("New schedule item", "פריט חדש בלו״ז"),
    edit: t("Edit schedule item", "עריכת פריט"),
    detail: item?.title,
    create: t("Create a team", "יצירת צוות"),
    join: t("Join a team", "הצטרפות לצוות"),
    invite: t("Invite teammates", "הזמנת חברי צוות"),
    settings: t("Team settings", "הגדרות צוות"),
    delete: t("Delete this item?", "למחוק את הפריט?"),
  };
  const noticeType = (v) =>
    ({
      ASSIGNMENT_CREATED: t("New assignment", "שיבוץ חדש"),
      ASSIGNMENT_UPDATED: t("Assignment changed", "שינוי בשיבוץ"),
      ASSIGNMENT_CANCELLED: t("Assignment cancelled", "ביטול שיבוץ"),
      REMINDER: t("Reminder", "תזכורת"),
      SWAP_REQUESTED: t("Swap requested", "בקשת החלפה"),
      SWAP_APPROVED: t("Swap accepted", "החלפה אושרה"),
      SWAP_EXPIRED: t("Swap expired", "בקשת החלפה פגה"),
    })[v];
  function noticeBody(value) {
    const labels = {
      "Removed from assignment": "הוסרת מהשיבוץ",
      "Item cancelled": "הפריט בוטל",
      "Please confirm your assignment": "נא לאשר את השיבוץ",
      "No replacement before the deadline": "לא נמצא מחליף לפני המועד האחרון",
      "In progress": "מתקיים כעת",
      "Starting soon": "מתחיל בקרוב",
      Assigned: "שובצת",
      Title: "כותרת",
      Start: "התחלה",
      End: "סיום",
      Location: "מיקום",
      Notes: "הערות",
      Type: "סוג",
      Team: "צוות",
    };
    return value
      .split(" · ")
      .map((part) => {
        if (lang === "he") {
          const key = Object.keys(labels).find(
            (k) => part === k || part.startsWith(k + " "),
          );
          if (key) part = labels[key] + part.slice(key.length);
        }
        return part.replace(
          /\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(?:\.\d+)?Z/g,
          (d) => fmt(d, { month: "short", day: "numeric" }) + " " + clock(d),
        );
      })
      .join(" · ");
  }
  const empty = (heading, caption) => (
    <div className="empty">
      <Icon name={page} />
      <h3>{heading}</h3>
      <p>{caption}</p>
    </div>
  );
  const row = (i) => (
    <button
      className={"event-row " + (i.type || "EVENT")}
      key={i.id}
      onClick={() => detail(i)}
    >
      <span className="times" dir="ltr">
        <strong>{clock(i.startAt)}</strong>
        <small>{i.endAt && clock(i.endAt)}</small>
      </span>
      <span className="stripe" />
      <span className="event-info">
        <strong>{i.title}</strong>
        <small>
          <Icon name="pin" />
          {i.location}
        </small>
      </span>
      <span className="pill">{typeName(i.type, t)}</span>
    </button>
  );
  return (
    <div className="app">
      <aside className="rail">
        <Mark />
        {teams.length > 0 && (
          <select
            aria-label={t("Active team", "צוות פעיל")}
            className="team-picker"
            value={team.id}
            onChange={(e) => choose(Number(e.target.value))}
          >
            {teams.map((g) => (
              <option value={g.id} key={g.id}>
                {g.name}
              </option>
            ))}
          </select>
        )}
        <select
          className="mobile-nav"
          aria-label={t("Navigation", "ניווט")}
          value={page}
          onChange={(e) => setPage(e.target.value)}
        >
          {Object.entries(names).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
        <nav>
          {Object.entries(names).map(([k, v]) => (
            <button
              className={page === k ? "active" : ""}
              key={k}
              onClick={() => setPage(k)}
            >
              <Icon name={k} />
              {v}
              {k === "inbox" && notices.some((n) => !n.read) && (
                <i className="unread" />
              )}
            </button>
          ))}
        </nav>
        <div className="team-actions">
          <button disabled={locked} onClick={() => setModal("create")}>
            ＋ {t("Create team", "יצירת צוות")}
          </button>
          <button disabled={locked} onClick={() => setModal("join")}>
            {t("Join with invitation", "הצטרפות בהזמנה")}
          </button>
        </div>
        <div className="rail-foot">
          <span className="avatar">{user.firstName.slice(0, 1)}</span>
          <b>
            {user.firstName} {user.lastName}
          </b>
          <button
            disabled={locked}
            aria-label={t("Sign out", "יציאה")}
            onClick={() => mutate("/auth/logout")}
          >
            <Icon name="logout" />
          </button>
        </div>
      </aside>
      <main className="workspace">
        <header className="top">
          <span>{team?.name || t("Workspace", "סביבת עבודה")}</span>
          <Language {...{ lang, setLang }} />
        </header>
        <div className="content">
          <div className="page-title">
            <div>
              <h1>{names[page]}</h1>
            </div>
            {edit && ["calendar", "person"].includes(page) && (
              <button
                disabled={locked}
                className="primary"
                onClick={() => setModal("new")}
              >
                ＋ {t("New item", "פריט חדש")}
              </button>
            )}
          </div>
          <BrowserAlerts
            userId={user.id}
            notices={notices}
            visible={page === "inbox"}
            t={t}
            noticeBody={noticeBody}
          />
          {page === "inbox" ? (
            <section className="card">
              <div className="section-head">
                <h2>{t("Recent activity", "פעילות אחרונה")}</h2>
                <button
                  className="subtle"
                  disabled={locked || !notices.some((n) => !n.read)}
                  onClick={() => mutate("/notifications/read")}
                >
                  {t("Mark all read", "סימון הכול כנקרא")}
                </button>
              </div>
              {notices.length
                ? notices.map((n) => (
                    <article className="line" key={n.id}>
                      <div>
                        <small>
                          {noticeType(n.type)} ·{" "}
                          {fmt(n.at, { day: "numeric", month: "short" })}{" "}
                          {clock(n.at)}
                        </small>
                        <h3>
                          {n.title} {!n.read && <i className="unread" />}
                        </h3>
                        <p>{noticeBody(n.message)}</p>
                      </div>
                    </article>
                  ))
                : empty(
                    t("Inbox is clear", "אין התראות"),
                    t(
                      "Assignment changes and reminders appear here.",
                      "כאן יופיעו שינויים בשיבוצים ותזכורות.",
                    ),
                  )}
            </section>
          ) : !team ? (
            <section className="onboard card">
              <div>
                <h2>{t("Your first team", "הצוות הראשון שלך")}</h2>
                <p>
                  {t(
                    "Create a team to schedule your first item, or join with an invitation.",
                    "צרו צוות כדי להוסיף את הפריט הראשון, או הצטרפו בהזמנה.",
                  )}
                </p>
                <div className="actions">
                  <button
                    disabled={locked}
                    className="primary"
                    onClick={() => setModal("create")}
                  >
                    {t("Create team", "יצירת צוות")}
                  </button>
                  <button disabled={locked} onClick={() => setModal("join")}>
                    {t("Join team", "הצטרפות לצוות")}
                  </button>
                </div>
              </div>
            </section>
          ) : page === "team" ? (
            <section className="card">
              <div className="section-head">
                <h2>
                  {team.name} <small>({people.length})</small>
                </h2>
                {owner && (
                  <div className="actions">
                    <button
                      disabled={locked}
                      onClick={() => setModal("settings")}
                    >
                      {t("Settings", "הגדרות")}
                    </button>
                    <button
                      className="primary"
                      disabled={locked}
                      onClick={() => setModal("invite")}
                    >
                      {t("Invite", "הזמנה")}
                    </button>
                  </div>
                )}
              </div>
              {team.description && <p>{team.description}</p>}
              {people.map((p) => (
                <div className="line" key={p.id}>
                  <span className="avatar">{p.name[0]}</span>
                  <strong>{p.name}</strong>
                  {owner && p.role !== "OWNER" ? (
                    <select
                      aria-label={p.name}
                      disabled={locked}
                      value={p.role}
                      onChange={(e) =>
                        mutate(
                          teamPath + "/members/" + p.id + "/" + e.target.value,
                          "PUT",
                        )
                      }
                    >
                      <option value="VIEWER">{roleName("VIEWER", t)}</option>
                      <option value="EDITOR">{roleName("EDITOR", t)}</option>
                    </select>
                  ) : (
                    <small>{roleName(p.role, t)}</small>
                  )}
                  {owner && p.id !== self.id && (
                    <button
                      disabled={locked}
                      className="danger"
                      aria-label={t("Remove ", "הסרת ") + p.name}
                      onClick={() => openDeparture(p)}
                    >
                      {t("Remove", "הסרה")}
                    </button>
                  )}
                </div>
              ))}
              <button
                className="leave-team danger"
                disabled={locked}
                onClick={() => openDeparture(self)}
              >
                {t("Leave team", "עזיבת הצוות")}
              </button>
            </section>
          ) : page === "swap" ? (
            <section className="card">
              <div className="section-head">
                <h2>{t("Open requests", "בקשות פתוחות")}</h2>
                <button
                  className="primary"
                  disabled={locked}
                  onClick={() => setModal("request")}
                >
                  {t("Request swap", "בקשת החלפה")}
                </button>
              </div>
              {offers.map((s) => {
                const i = all.find((it) =>
                  it.seats.some((a) => a.id === s.assignment),
                );
                return (
                  <div className="line" key={s.id}>
                    <div>
                      <small>
                        {people.find((p) => p.id === s.member)?.name}
                      </small>
                      <h3>{i.title}</h3>
                      <p>
                        {fmt(i.startAt, {
                          weekday: "short",
                          day: "numeric",
                          month: "short",
                        })}{" "}
                        · {clock(i.startAt)} · {i.location}
                      </p>
                      <small>
                        {t("Closes", "נסגר")}{" "}
                        {fmt(s.expiresAt, { day: "numeric", month: "short" })}{" "}
                        {clock(s.expiresAt)}
                      </small>
                    </div>
                    <button
                      disabled={locked || !!mine(i)}
                      onClick={() =>
                        mutate(teamPath + "/swaps/" + s.id + "/accept")
                      }
                    >
                      {s.member === self.id
                        ? t("Your open request", "הבקשה שלך פתוחה")
                        : mine(i)
                          ? t("Already assigned", "כבר משובץ")
                          : t("Cover assignment", "קבלת השיבוץ")}
                    </button>
                  </div>
                );
              })}
              {!offers.length &&
                empty(
                  t("No open swaps", "אין בקשות החלפה"),
                  t(
                    "Members can request a replacement from their assignment details.",
                    "אפשר לבקש החלפה מתוך פרטי השיבוץ האישי.",
                  ),
                )}
            </section>
          ) : (
            <div className="dashboard">
              <section className="card agenda">
                <div className="section-head">
                  <div className="month">
                    <h2>
                      {fmt(week, {
                        day: "numeric",
                        month: "long",
                        year: "numeric",
                      })}
                    </h2>
                  </div>
                  <div className="actions">
                    <button
                      className="icon"
                      aria-label={t("Previous week", "השבוע הקודם")}
                      onClick={() => setDate(plus(date, -7))}
                    >
                      {lang === "en" ? "‹" : "›"}
                    </button>
                    <button
                      onClick={() => {
                        setDate(new Date());
                        setOnlyDay(false);
                      }}
                    >
                      {t("Today", "היום")}
                    </button>
                    <button
                      className="icon"
                      aria-label={t("Next week", "השבוע הבא")}
                      onClick={() => setDate(plus(date, 7))}
                    >
                      {lang === "en" ? "›" : "‹"}
                    </button>
                  </div>
                </div>
                <div className="week">
                  {days.map((d) => (
                    <button
                      key={+d}
                      aria-pressed={onlyDay && dateKey(d) === dateKey(date)}
                      className={
                        dateKey(d) === dateKey(onlyDay ? date : new Date())
                          ? "picked"
                          : ""
                      }
                      onClick={() => {
                        setDate(d);
                        setOnlyDay(true);
                      }}
                    >
                      <small>{fmt(d, { weekday: "short" })}</small>
                      <strong>{d.getDate()}</strong>
                      <i
                        style={{
                          opacity: all.some(
                            (i) => dateKey(new Date(i.startAt)) === dateKey(d),
                          )
                            ? 1
                            : 0,
                        }}
                      />
                    </button>
                  ))}
                </div>
                <div className="section-head">
                  <h3>
                    {onlyDay
                      ? fmt(date, { weekday: "long" })
                      : t("Weekly agenda", "סדר השבוע")}
                  </h3>
                  {onlyDay ? (
                    <button className="text" onClick={() => setOnlyDay(false)}>
                      {t("Show week", "הצגת השבוע")}
                    </button>
                  ) : (
                    <span className="count">{shown.length}</span>
                  )}
                </div>
                {shown.map((i, idx) => (
                  <div key={i.id}>
                    {(!idx ||
                      dateKey(new Date(shown[idx - 1].startAt)) !==
                        dateKey(new Date(i.startAt))) && (
                      <div className="date-label">
                        {fmt(i.startAt, {
                          weekday: "long",
                          day: "numeric",
                          month: "short",
                        })}
                      </div>
                    )}
                    {row(i)}
                  </div>
                ))}
                {!shown.length &&
                  empty(
                    t("Nothing scheduled", "אין פריטים בלו״ז"),
                    edit
                      ? t(
                          "Add an item or choose another week.",
                          "הוסיפו פריט או בחרו שבוע אחר.",
                        )
                      : t(
                          "Your team’s scheduled items will appear here.",
                          "כאן יופיעו פריטי הלו״ז של הצוות.",
                        ),
                  )}
              </section>
              <aside className="sidecards">
                <section className="next-card">
                  <div>
                    <div className="eyebrow">
                      {t("Next assignment", "השיבוץ הבא שלך")}
                    </div>
                    <h2>
                      {next?.title ||
                        t("No upcoming assignments", "אין שיבוצים קרובים")}
                    </h2>
                    <p>
                      {next
                        ? fmt(next.startAt, {
                            weekday: "short",
                            day: "numeric",
                            month: "short",
                          }) +
                          " · " +
                          clock(next.startAt)
                        : ""}
                    </p>
                    {next && (
                      <button onClick={() => detail(next)}>
                        {t("View details", "הצגת פרטים")}
                      </button>
                    )}
                  </div>
                </section>
                <section className="card">
                  <div className="section-head">
                    <h3>{t("Your team", "הצוות שלך")}</h3>
                    <Icon name="team" />
                  </div>
                  {people.slice(0, 3).map((p) => (
                    <div key={p.id} className="person-row">
                      <span className="avatar">{p.name[0]}</span>
                      <div>
                        <strong>{p.name}</strong>
                        <small>{roleName(p.role, t)}</small>
                      </div>
                    </div>
                  ))}
                  <button
                    className="subtle full"
                    onClick={() => setPage("team")}
                  >
                    {t("Manage team", "פרטי הצוות")}
                  </button>
                </section>
              </aside>
            </div>
          )}
        </div>
      </main>
      {modal && (
        <Modal
          title={titleMap[modal]}
          onClose={close}
          closeLabel={t("Close", "סגירה")}
        >
          {errorText && (
            <p className="inline-error" role="alert">
              {errorText}
            </p>
          )}
          {modal === "create" && (
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                const id = await mutate("/teams", "POST", input(e));
                if (id !== false) choose(id);
              }}
            >
              <label>
                {t("Team name", "שם הצוות")}
                <input required maxLength="50" name="name" autoFocus />
              </label>
              <label>
                {t("Description", "תיאור")}
                <textarea name="description" maxLength="255" />
              </label>
              <button disabled={locked} className="primary full">
                {t("Create team", "יצירת צוות")}
              </button>
            </form>
          )}
          {modal === "join" && (
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                const raw = input(e).code.trim();
                let code = raw;
                try {
                  code = new URL(raw).searchParams.get("join") || raw;
                } catch {
                  /* A bare code is also accepted. */
                }
                const id = await mutate("/join/" + encodeURIComponent(code));
                if (id !== false) {
                  history.replaceState(null, "", location.pathname);
                  choose(id);
                }
              }}
            >
              <label>
                {t("Invitation link or code", "קישור או קוד הזמנה")}
                <input required name="code" defaultValue={invite} autoFocus />
              </label>
              <button className="primary full" disabled={locked}>
                {t("Join team", "הצטרפות לצוות")}
              </button>
            </form>
          )}
          {modal === "invite" && (
            <>
              <label>
                {t(
                  "Share this link to invite a viewer",
                  "שתפו את הקישור כדי להזמין צופה",
                )}
                <input
                  readOnly
                  dir="ltr"
                  value={location.origin + "/?join=" + team.inviteCode}
                  onFocus={(e) => e.target.select()}
                />
              </label>
              <button
                className="primary full"
                onClick={async () => {
                  try {
                    await navigator.clipboard.writeText(
                      location.origin + "/?join=" + team.inviteCode,
                    );
                    setCopied(true);
                  } catch {
                    document.querySelector("dialog input")?.select();
                  }
                }}
              >
                {copied ? t("Copied", "הועתק") : t("Copy link", "העתקת קישור")}
              </button>
            </>
          )}
          {modal === "request" && (
            <>
              {eligible.length ? (
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    const id = Number(input(e).assignment);
                    const choice = eligible.find((i) => i.id === id);
                    if (choice) requestSwap(choice);
                  }}
                >
                  <label>
                    {t("Your assignment", "השיבוץ שלך")}
                    <select name="assignment" required>
                      {eligible.map((i) => (
                        <option key={i.id} value={i.id}>
                          {i.title} ·{" "}
                          {fmt(i.startAt, { day: "numeric", month: "short" })}{" "}
                          {clock(i.startAt)}
                        </option>
                      ))}
                    </select>
                  </label>
                  <button className="primary" disabled={locked}>
                    {t("Post request", "פרסום הבקשה")}
                  </button>
                </form>
              ) : (
                <p>
                  {t(
                    "You can request a swap for your own assignments more than one hour before they start. Existing requests appear on the board.",
                    "אפשר לבקש החלפה לשיבוצים שלך עד שעה לפני ההתחלה. בקשות קיימות מופיעות בלוח.",
                  )}
                </p>
              )}
            </>
          )}
          {(modal === "leave" || modal === "remove") && departing && (
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                const successor = input(e).successor;
                const result = await act(
                  modal === "remove"
                    ? teamPath + "/members/" + departing.id
                    : teamPath +
                        "/leave" +
                        (successor ? "?successor=" + successor : ""),
                  modal === "remove" ? "DELETE" : "POST",
                );
                if (result !== false && modal === "leave") choose(null);
              }}
            >
              <p>
                {modal === "remove"
                  ? t(
                      "Remove " +
                        departing.name +
                        " from " +
                        team.name +
                        "? The invitation link will change.",
                      "להסיר את " +
                        departing.name +
                        " מהצוות " +
                        team.name +
                        "? קישור ההזמנה יוחלף.",
                    )
                  : t(
                      "Leave " + team.name + "?",
                      "לעזוב את " + team.name + "?",
                    )}
              </p>
              <p>
                {people.length === 1
                  ? t(
                      "You are the last member. Leaving will close this team and disable its invitation link.",
                      "זהו החבר האחרון בצוות. העזיבה תסגור את הצוות ותבטל את קישור ההזמנה.",
                    )
                  : t(
                      "Other assignees keep shared work. The owner takes over items left without an assignee.",
                      "שיבוצים משותפים יישארו אצל שאר המשתתפים. פריטים שיישארו ללא משובצים יעברו למנהל הצוות.",
                    )}
              </p>
              {modal === "leave" && owner && people.length > 1 && (
                <label>
                  {t("New owner", "מנהל הצוות החדש")}
                  <select required name="successor" defaultValue="">
                    <option value="" disabled>
                      {t("Choose a teammate", "בחירת חבר צוות")}
                    </option>
                    {people
                      .filter((p) => p.id !== self.id)
                      .map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.name}
                        </option>
                      ))}
                  </select>
                </label>
              )}
              <div className="actions">
                <button type="button" onClick={close}>
                  {t("Cancel", "ביטול")}
                </button>
                <button className="danger" disabled={locked}>
                  {modal === "leave"
                    ? t("Leave team", "עזיבת הצוות")
                    : t("Remove member", "הסרת חבר הצוות")}
                </button>
              </div>
            </form>
          )}
          {modal === "settings" && team && owner && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const v = input(e);
                act(teamPath + "/settings", "PUT", {
                  reminder: Number(v.reminder),
                  autoConfirm: v.autoConfirm ? Number(v.autoConfirm) : null,
                });
              }}
            >
              <label>
                {t(
                  "Remind before start (minutes)",
                  "תזכורת לפני ההתחלה (דקות)",
                )}
                <input
                  required
                  type="number"
                  min="0"
                  max="10080"
                  name="reminder"
                  defaultValue={team.settings.reminder}
                />
              </label>
              <label>
                {t(
                  "Auto-confirm after (minutes, optional)",
                  "אישור אוטומטי אחרי (דקות, אופציונלי)",
                )}
                <input
                  type="number"
                  min="1"
                  max="10080"
                  name="autoConfirm"
                  defaultValue={team.settings.autoConfirm ?? ""}
                />
              </label>
              <button className="primary full" disabled={locked}>
                {t("Save settings", "שמירת הגדרות")}
              </button>
            </form>
          )}
          {(modal === "new" || (modal === "edit" && item)) && (
            <ItemForm
              {...{ t, people, self, day: date, busy: locked }}
              item={modal === "edit" ? item : null}
              save={async (body) => {
                const res = await act(
                  teamPath + "/items" + (modal === "edit" ? "/" + item.id : ""),
                  modal === "edit" ? "PUT" : "POST",
                  body,
                );
                if (res !== false) {
                  setDate(new Date(body.startAt));
                  setOnlyDay(false);
                }
              }}
            />
          )}
          {modal === "detail" && item && (
            <>
              <div className="fact">
                <Icon name="clock" />
                {fmt(item.startAt, {
                  weekday: "long",
                  month: "short",
                  day: "numeric",
                })}{" "}
                · {clock(item.startAt)}{" "}
                {item.endAt &&
                  "— " +
                    fmt(item.endAt, { month: "short", day: "numeric" }) +
                    " " +
                    clock(item.endAt)}
              </div>
              <div className="fact">
                <Icon name="pin" />
                {item.location}
              </div>
              {item.description && <p>{item.description}</p>}
              <h3>{t("Assignments", "שיבוצים")}</h3>
              {item.seats.map((s) => (
                <div className="line" key={s.id}>
                  <b>
                    {s.name || people.find((p) => p.id === s.member)?.name}
                    {s.lead && " ★"}
                  </b>
                  <small>{statusName(s.status, t)}</small>
                </div>
              ))}
              {seat && (
                <div className="actions">
                  <button
                    disabled={locked || seat.status === "CONFIRMED"}
                    onClick={() =>
                      act(
                        teamPath + "/assignments/" + seat.id + "/CONFIRMED",
                        "PUT",
                      )
                    }
                  >
                    {t("Confirm", "אישור")}
                  </button>
                  <button
                    disabled={locked || seat.status === "DECLINED"}
                    onClick={() =>
                      act(
                        teamPath + "/assignments/" + seat.id + "/DECLINED",
                        "PUT",
                      )
                    }
                  >
                    {t("Decline", "דחייה")}
                  </button>
                  <button
                    disabled={locked || !!swapReason(item)}
                    onClick={() => requestSwap(item)}
                  >
                    {t("Request swap", "בקשת החלפה")}
                  </button>
                </div>
              )}
              {swapReason(item) && <p className="reason">{swapReason(item)}</p>}
              {edit && (
                <div className="actions">
                  <button
                    disabled={locked}
                    className="primary"
                    onClick={() => setModal("edit")}
                  >
                    {t("Edit item", "עריכה")}
                  </button>
                  <button
                    disabled={
                      locked || !item.seats.some((s) => s.status === "PENDING")
                    }
                    onClick={() =>
                      act(teamPath + "/items/" + item.id + "/remind")
                    }
                  >
                    {t("Remind pending", "תזכורת לממתינים")}
                  </button>
                  <button
                    disabled={locked}
                    className="danger"
                    onClick={() => setModal("delete")}
                  >
                    {t("Delete", "מחיקה")}
                  </button>
                </div>
              )}
            </>
          )}
          {modal === "delete" && item && (
            <>
              <p>{item.title}</p>
              <div className="actions">
                <button onClick={close}>{t("Keep item", "ביטול")}</button>
                <button
                  disabled={locked}
                  className="danger"
                  onClick={() => act(teamPath + "/items/" + item.id, "DELETE")}
                >
                  {t("Delete item", "מחיקת פריט")}
                </button>
              </div>
            </>
          )}
        </Modal>
      )}
    </div>
  );
}
