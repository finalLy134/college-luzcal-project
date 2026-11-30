export const dateKey = (d) =>
  [
    d.getFullYear(),
    String(d.getMonth() + 1).padStart(2, "0"),
    String(d.getDate()).padStart(2, "0"),
  ].join("-");
export function plus(d, n) {
  const v = new Date(d);
  v.setDate(v.getDate() + n);
  return v;
}
export function weekOf(d) {
  const v = plus(d, -d.getDay());
  v.setHours(0, 0, 0, 0);
  return v;
}
export function stamp(d) {
  return dateKey(d) + "T" + d.toTimeString().slice(0, 5);
}
export const typeName = (v, t) =>
  ({
    EVENT: t("Event", "אירוע"),
    TASK: t("Task", "משימה"),
    SHIFT: t("Shift", "משמרת"),
  })[v] || t("Event", "אירוע");
export const roleName = (v, t) =>
  ({
    OWNER: t("Owner", "מנהל"),
    EDITOR: t("Editor", "עורך"),
    VIEWER: t("Viewer", "צופה"),
  })[v];
export const statusName = (v, t) =>
  ({
    PENDING: t("Pending", "ממתין"),
    CONFIRMED: t("Confirmed", "אושר"),
    DECLINED: t("Declined", "נדחה"),
  })[v];
