# ארכיטקטורת השרת של LuzCal

## חלוקת אחריות

בקשת HTTP מגיעה ל־Controller המתאים למשאב. ה־Controller מעביר את הקלט ל־Service, שמרכז את הפעולה העסקית ואת גבול הטרנזקציה. הגישה לנתונים מתבצעת דרך ממשקי Spring Data JPA ב־`repository`.

| תחום | Controller | Service | Repository מרכזי |
| --- | --- | --- | --- |
| צוותים וחברות | TeamController | TeamService | GroupRepository, GroupMemberRepository, GroupSettingsRepository |
| פריטי לו״ז | ItemController | ItemService | ScheduleItemRepository |
| שיבוצים ואישור | AuthController | GET | `/auth/options` |
| AuthController | GET | `/auth/csrf` |
| AuthController | POST | `/auth/register` |
| AuthController | POST | `/auth/login` |
| UserController | GET | `/users/me` |
| UserController | PATCH | `/users/me` |
| UserController | GET | `/users/availability` |
| AssignmentController | ItemService, AssignmentService | AssignmentRepository |
| החלפות | SwapController | SwapService | SwapRequestRepository |
| התראות | NotificationController | NotificationService | NotificationRepository |
| תמונת מצב ללוח | WorkspaceQueryController | WorkspaceQueryService | ממשקי הקריאה של הצוותים, הפריטים, השיבוצים וההתראות |
| תזמון מחזורי | ScheduleClock | SchedulingService | AssignmentRepository, SwapRequestRepository |
| חשבונות | AuthController, UserController | AuthService, UserService | UserRepository |

למשל, SwapService משתמש ב־TeamService לקבלת חברי הצוות וב־AssignmentService לאיתור שיבוץ. שליחת התראה נעשית דרך NotificationService. הטרנזקציה של קבלת ההחלפה כוללת את נעילת הצוות, עדכון השיבוץ ויצירת ההתראות.

## מבנה תלות

```mermaid
flowchart LR
  TeamController --> TeamService --> GroupRepository
  ItemController --> ItemService --> ScheduleItemRepository
  AssignmentController --> ItemService
  SwapController --> SwapService --> SwapRequestRepository
  NotificationController --> NotificationService --> NotificationRepository
  SwapService --> TeamService
  SwapService --> AssignmentService --> AssignmentRepository
  SwapService --> NotificationService
  ScheduleClock --> SchedulingService
```

## טרנזקציות ובדיקות

קריאת ההתראות ב־NotificationService.latest מסומנת readOnly. פעולות שינוי מסומנות ב־`@Transactional` ברמת המתודה. נעילת הצוות מוגדרת בשאילתת `findLocked` ב־GroupRepository. תמונת המצב של הלוח נשארת בטרנזקציה רגילה משום שהיא עשויה להשלים הגדרות או קוד הזמנה חסרים בנתונים קיימים. שירותים מקבלים את ממשקי המאגר בהזרקת בנאי, ולכן אפשר להחליף אותם ב־Mockito בבדיקת יחידה.

להרצת הבדיקות מתוך `backend` הפעילו `mvn test` או `.\mvnw.cmd test`. בדיקת SwapRaceTest מפעילה שני ניסיונות קבלה במקביל ובודקת שרק אחד מצליח. בדיקות ההקשר והמרוץ משתמשות במסד H2 בזיכרון.

## נתיבי API

כל הנתיבים הבאים יחסיים ל־`/api`. שמות הנתיבים נשמרו לאחר הפיצול.

| Controller | שיטה | נתיב |
| --- | --- | --- |
| AuthController | GET | `/auth/options` |
| AuthController | GET | `/auth/csrf` |
| AuthController | POST | `/auth/register` |
| AuthController | POST | `/auth/login` |
| UserController | GET | `/users/me` |
| UserController | PATCH | `/users/me` |
| UserController | GET | `/users/availability` |
| AssignmentController | PUT | `/teams/{team}/assignments/{id}/{status}` |
| ItemController | POST | `/teams/{team}/items` |
| ItemController | PUT | `/teams/{team}/items/{id}` |
| ItemController | DELETE | `/teams/{team}/items/{id}` |
| ItemController | POST | `/teams/{team}/items/{id}/remind` |
| NotificationController | POST | `/notifications/read` |
| SwapController | POST | `/teams/{team}/assignments/{id}/swap` |
| SwapController | POST | `/teams/{team}/swaps/{id}/accept` |
| TeamController | POST | `/teams/{team}/leave` |
| TeamController | DELETE | `/teams/{team}/members/{member}` |
| TeamController | POST | `/teams` |
| TeamController | POST | `/join/{code}` |
| TeamController | PUT | `/teams/{team}/members/{member}/{role}` |
| TeamController | PUT | `/teams/{team}/settings` |
| WorkspaceQueryController | GET | `/workspace` |

## עקיבות

| דרישה | מימוש | בדיקה |
| --- | --- | --- |
| יצירת צוות והצטרפות | TeamService, GroupRepository | יצירת צוות והצטרפות בקוד ב־SwapRaceTest |
| יצירת פריט ושיבוץ | ItemService, ScheduleItemRepository, AssignmentRepository | יצירת פריט ושיבוץ ב־SwapRaceTest |
| בקשת החלפה וקבלה יחידה | SwapService, SwapRequestRepository | SwapRaceTest |
| תזכורות ופקיעת החלפות | SchedulingService, ScheduleClock | בדיקה ידנית של התראה לאחר מועד התזכורת או הפקיעה |
| הצגת לוח | WorkspaceQueryService | בדיקת תמונת המצב דרך GET /api/workspace |

בדיקת TeamServiceTest מחליפה את GroupRepository במוק ובודקת תשובת 404 לצוות שאינו קיים ללא מסד נתונים.
