import { useState } from "react";
import { stamp, typeName } from "./calendar";
export default function ItemForm({ item, day, people, self, t, save, busy }) {
  const [version] = useState(item?.version);
  const start = new Date(day);
  start.setHours(9, 0, 0, 0);
  const now = new Date();
  if (
    start.toDateString() === now.toDateString() &&
    start.getTime() <= now.getTime() + 3600000
  ) {
    start.setTime(now.getTime());
    start.setHours(now.getHours() + 2, 0, 0, 0);
  }
  const [members, setMembers] = useState(
    item
      ? item.seats
          .map((s) => s.member)
          .filter((id) => people.some((p) => p.id === id))
      : [self.id],
  );
  const [lead, setLead] = useState(
    item?.seats.find((s) => s.lead && members.includes(s.member))?.member ||
      members[0] ||
      "",
  );
  const [from, setFrom] = useState(
    stamp(item ? new Date(item.startAt) : start),
  );
  const [until, setUntil] = useState(() =>
    stamp(
      item?.endAt ? new Date(item.endAt) : new Date(+new Date(from) + 3600000),
    ),
  );
  function changeStart(value) {
    if (value) {
      const duration = new Date(until) - new Date(from);
      setUntil(
        stamp(new Date(+new Date(value) + (duration > 0 ? duration : 3600000))),
      );
    }
    setFrom(value);
  }
  function toggle(id) {
    const next = members.includes(id)
      ? members.filter((v) => v !== id)
      : [...members, id];
    setMembers(next);
    if (!next.includes(lead)) setLead(next[0] || "");
  }
  function submit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.target));
    save({
      ...data,
      members,
      lead: Number(lead),
      startAt: new Date(from).toISOString(),
      endAt: new Date(data.endAt).toISOString(),
      version,
    });
  }
  return (
    <form onSubmit={submit}>
      <label>
        {t("Title", "כותרת")}
        <input
          autoFocus
          required
          name="title"
          maxLength="50"
          defaultValue={item?.title}
        />
      </label>
      <div className="form-grid">
        <label>
          {t("Type", "סוג")}
          <select name="type" defaultValue={item?.type || "EVENT"}>
            {["EVENT", "SHIFT", "TASK"].map((v) => (
              <option key={v} value={v}>
                {typeName(v, t)}
              </option>
            ))}
          </select>
        </label>
        <label>
          {t("Location", "מיקום")}
          <input
            required
            maxLength="100"
            name="location"
            defaultValue={item?.location}
          />
        </label>
        <label>
          {t("Starts", "התחלה")}
          <input
            required
            type="datetime-local"
            value={from}
            onChange={(e) => changeStart(e.target.value)}
          />
        </label>
        <label>
          {t("Ends", "סיום")}
          <input
            required
            type="datetime-local"
            name="endAt"
            min={from ? stamp(new Date(+new Date(from) + 60000)) : undefined}
            value={until}
            onChange={(e) => setUntil(e.target.value)}
          />
        </label>
      </div>
      <fieldset>
        <legend>{t("Assigned members", "משתתפים משובצים")}</legend>
        {people.map((p) => (
          <label className="check" key={p.id}>
            <input
              type="checkbox"
              checked={members.includes(p.id)}
              onChange={() => toggle(p.id)}
            />
            {p.name}
          </label>
        ))}
      </fieldset>
      <label>
        {t("Responsible lead", "אחראי ראשי")}
        <select
          required
          value={lead}
          onChange={(e) => setLead(Number(e.target.value))}
        >
          {!members.length && <option value="" />}
          {people
            .filter((p) => members.includes(p.id))
            .map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
        </select>
      </label>
      <label>
        {t("Notes", "הערות")}
        <textarea
          name="description"
          maxLength="255"
          defaultValue={item?.description}
        />
      </label>
      <button className="primary full" disabled={busy || !members.length}>
        {t("Save item", "שמירת פריט")}
      </button>
    </form>
  );
}
