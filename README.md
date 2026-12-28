# LuzCal
This project is a Full Stack application for Schedule Management across individuals or groups of people working together.
The Tech Stack we chose for this project is Spring Boot for the Backend Development and React for Frontend Development.
A portion of the code written in this repository was hand-written by ourselves and the other part AI generated using Codex.

<div align="center">
	<code><img width="50" src="https://raw.githubusercontent.com/marwin1991/profile-technology-icons/refs/heads/main/icons/java.png" alt="Java" title="Java"/></code>
	<code><img width="50" src="https://raw.githubusercontent.com/marwin1991/profile-technology-icons/refs/heads/main/icons/spring_boot.png" alt="Spring Boot" title="Spring Boot"/></code>
	<code><img width="50" src="https://raw.githubusercontent.com/marwin1991/profile-technology-icons/refs/heads/main/icons/rest.png" alt="REST" title="REST"/></code>
	<code><img width="50" src="https://raw.githubusercontent.com/marwin1991/profile-technology-icons/refs/heads/main/icons/react.png" alt="React" title="React"/></code>
	<code><img width="50" src="https://raw.githubusercontent.com/marwin1991/profile-technology-icons/refs/heads/main/icons/mysql.png" alt="MySQL" title="MySQL"/></code>
</div>

## Run locally on Windows

Install Java 21 and Node.js 22.12 or newer. From the repository root, start the API in one PowerShell window.

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

The local profile stores the database in `backend/data/` and keeps teams between restarts. For MySQL, create the `luzcal` database, supply `DB_USERNAME` and `DB_PASSWORD`, and omit the local profile. The default connection uses port 3308. Override `SPRING_DATASOURCE_URL` to use another address.

In a second PowerShell window, start the frontend from the repository root.

```powershell
cd frontend
npm ci
npm run dev
```

Open [LuzCal](http://localhost:5173). Register an account, create a team, then open **Members → Invite**. A teammate can open the invitation in a separate browser profile and register or sign in. Each new member joins as a viewer. The owner can promote a teammate to editor from the member list.

## Scheduling

- Choose **New item** to add a shift, event, or task with a start and end time, location, assignees, and one responsible lead.
- Open an item to confirm, decline, or request a swap. Another team member can cover the assignment from the swap board. The first successful acceptance transfers the assignment. Requests close one hour before the start.
- The inbox records assignment changes, cancellations, swap outcomes, and reminders. Team owners can set reminder and automatic confirmation intervals in **Members → Settings**.
- Use the language button to switch between English and Hebrew. Dates and layout direction follow the selected language. Times display in the viewer’s local time zone.
- The schedule refreshes every eight seconds while open. The production frontend caches the last successful workspace snapshot on the device. Sign out to clear it.

## Offline and notifications

To try offline reopening, keep the API running and use the production frontend from `frontend`.

```powershell
npm run build
npm run preview
```

Open [the preview](http://localhost:4173), sign in, and load the schedule once. After the service worker installs, disconnect and reload. The saved schedule opens read-only and syncs when the connection returns. Service workers require HTTPS or localhost.

The inbox offers opt-in system notifications on supporting browsers while LuzCal is running. Closed-app push and native lock-screen widgets are outside this version.

## Optional Google sign-in

Set `LUZCAL_GOOGLE_CLIENT_ID` and `LUZCAL_GOOGLE_CLIENT_SECRET` and include the `google` Spring profile, for example `local,google`. Register the callback for the frontend origin in Google Cloud, e.g. `http://localhost:5173/login/oauth2/code/google`. Accounts created with a password continue to use that sign-in method. Email matches alone do not link separate identities.

## Verification

Run `.\mvnw.cmd test` from `backend`. Tests use an isolated in-memory database and include two members racing to accept a single assignment. Run `npm run lint` and `npm run build` from `frontend`.

## Backend architecture

See the [Hebrew architecture guide](docs/architecture-he.md) for service responsibilities, repository dependencies, API routes and requirement traceability. The [lecturer guide](docs/LuzCal-guide.pdf) includes the database diagram, API list, permissions, SQL and traceability table.
