# Free Cloud Deployment Guide (TiDB Cloud Starter + Render)

Publish the **SE432 University Lab & Equipment Reservation System** online for your colleagues with **no credit card required** and a permanent HTTPS link (`https://<your-app>.onrender.com`).

| Component | Free Host | Free Tier Highlights |
|---|---|---|
| **Web App (Java / Tomcat 9)** | **Render** (Free Web Service, Docker) | No card required, permanent `*.onrender.com` HTTPS URL, auto-builds from GitHub `Dockerfile` |
| **Database (MySQL-compatible)** | **TiDB Cloud Starter** | No card required, 5 GiB storage, **no auto-pause** on inactivity, built-in browser SQL Editor |

---

## Step 1: Push to a NEW GitHub Repository

> **IMPORTANT — DO NOT PUSH TO THE EXISTING `origin`!**
> This local folder's git remote `origin` currently points to `https://github.com/SuleimanKh97/event-system.git`. Running `git push` before changing `origin` will overwrite the old `event-system` repository!

1. Open GitHub and create a **brand-new empty repository** (for example, `SE432-Lab-Reservation-System`). Leave **README**, **.gitignore**, and **License** unchecked.
2. In PowerShell, inside the project folder, point `origin` to your **new** repository and verify it before committing or pushing:

```powershell
# 1. Replace <YOUR_USERNAME> with your GitHub username
git remote set-url origin https://github.com/<YOUR_USERNAME>/SE432-Lab-Reservation-System.git

# 2. Verify origin NO LONGER points to event-system.git
git remote -v

# 3. Review files, commit, and push to the new repository
git status
git add -A
git commit -m "Initial commit: SE432 Lab Reservation System with Render + TiDB deployment"
git push -u origin main
```

---

## Step 2: Create the Free Database on TiDB Cloud Starter

1. Go to [tidbcloud.com](https://tidbcloud.com) and sign up for a free account (GitHub, Google, or email — **no credit card required**).
   > **Note:** Create a free **TiDB Cloud Starter** cluster inside your account — do **not** use the temporary unauthenticated **TiDB Cloud Zero** sandbox (Zero instances expire after 30 days).
2. Click **Create Cluster** → choose **Starter** (Free, 5 GiB) → pick the region closest to your Render region (e.g., US West / Oregon or Frankfurt) → click **Create**.
3. Once the cluster is ready, click **Connect** (top right) and save these three values for Step 3:
   - **Host** (e.g., `gateway01.us-west-2.prod.aws.tidbcloud.com`) → `DB_HOST`
   - **User** (e.g., `3abcXYZ.root`) → `DB_USER`
   - **Password** (click **Generate Password** and copy it immediately) → `DB_PASSWORD`
   - *(Port is `4000` and TLS is enabled by default — already pre-configured in `render.yaml`.)*
4. Initialize the schema and seed data once:
   - In your TiDB Cloud Starter cluster sidebar, open **SQL Editor**.
   - Open `campus_lab_db.sql` from this repository, copy its **entire contents**, paste it into the SQL Editor, and click **Run**.
   - Confirm that the `campus_lab_db` database and its 13 tables were created without errors.
   > **Warning:** Run `campus_lab_db.sql` **only once** during initial setup. It includes `DROP TABLE IF EXISTS`, so running it again later will wipe all reservations and accounts.

---

## Step 3: Deploy on Render for Free

1. Go to [render.com](https://render.com) and sign in with GitHub (**no credit card required**).
2. Deploy using **Option A (Recommended — Blueprint)** or **Option B (Manual)**:

### Option A: Blueprint (Fastest — uses `render.yaml`)
1. Click **New +** → **Blueprint**.
2. Select your new `SE432-Lab-Reservation-System` GitHub repository and click **Connect**.
3. Render automatically reads `render.yaml` (free tier, Docker build, port `4000`, TLS `VERIFY_IDENTITY`, upload dir) and asks you to fill in the 3 secret variables from Step 2:
   - `DB_HOST`
   - `DB_USER`
   - `DB_PASSWORD`
4. Click **Apply**. Wait ~3–5 minutes for Render to build the Docker image and start Tomcat.

### Option B: Manual Web Service
1. Click **New +** → **Web Service** → select your `SE432-Lab-Reservation-System` repository.
2. Configure:
   - **Runtime:** `Docker`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/`
3. Under **Environment Variables**, add:

| Key | Value |
|---|---|
| `DB_HOST` | *(from TiDB Cloud Connect)* |
| `DB_PORT` | `4000` |
| `DB_NAME` | `campus_lab_db` |
| `DB_USER` | *(from TiDB Cloud Connect)* |
| `DB_PASSWORD` | *(from TiDB Cloud Connect)* |
| `DB_SSL_MODE` | `VERIFY_IDENTITY` |
| `LAB_UPLOAD_DIR` | `/tmp/campus-lab-uploads` |
| `TZ` | `UTC` *(or your local timezone, e.g., `Asia/Riyadh`)* |

4. Click **Deploy Web Service**.

Once the service status shows **Live**, open your permanent URL (`https://<your-service-name>.onrender.com`) and share it with your colleagues!

---

## Notes for Your Colleagues & Security

### Built-in Demo Accounts
`campus_lab_db.sql` seeds four ready-to-test accounts (all share the password `Password123!`):

| Role | Email | Password |
|---|---|---|
| Student | `student@uni.edu` | `Password123!` |
| Faculty | `faculty@uni.edu` | `Password123!` |
| Lab Admin | `labadmin@uni.edu` | `Password123!` |
| System Admin | `admin@uni.edu` | `Password123!` |

> **Security Tip:** Before sharing the live URL widely, either change the seeded admin password or ask colleagues to register their own accounts from the registration page.

### Free-Tier Behavior to Know
- **Auto-sleep on Render Free:** Render spins down idle free web services after **15 minutes** without traffic. The first person to open the link after it sleeps will wait **~50 seconds** while Tomcat starts back up; after that, pages load normally.
- **Uploaded resource images reset on sleep/redeploy:** Render Free containers use an ephemeral filesystem (`/tmp/campus-lab-uploads`), so newly uploaded resource photos are cleared whenever the container sleeps or redeploys. Built-in seed resources are unaffected, and all reservations, users, and resources stay permanently saved in TiDB Cloud.
- **Local Timezone (`TZ`):** By default `TZ` is set to `UTC`. To display and validate reservation times in your university's local time, open Render → **Environment**, change `TZ` (for example, `Asia/Riyadh` or `America/New_York`), and trigger a redeploy.

---

## Backup Options

- **Railway Free Plan + TiDB Cloud Starter:** If you want an alternative to Render, deploy the same GitHub repository on [railway.com](https://railway.com) (free tier, no card required — 30-day/$5 trial followed by $1/mo free usage credit, fast wake from sleep, `*.up.railway.app` HTTPS). Railway auto-detects the `Dockerfile` and injects `$PORT`; set the exact same environment variables from Step 3 (`DB_HOST`, `DB_PORT=4000`, `DB_NAME=campus_lab_db`, `DB_USER`, `DB_PASSWORD`, `DB_SSL_MODE=VERIFY_IDENTITY`, `LAB_UPLOAD_DIR=/tmp/campus-lab-uploads`, `TZ`).
- **Instant temporary demo from your laptop:** If you just need a quick live demo link during a presentation while Tomcat is running locally on port `8080`, run:
  ```powershell
  cloudflared tunnel --url http://localhost:8080
  ```
  Cloudflare Quick Tunnels are free, require no account, and print an instant temporary `https://<random>.trycloudflare.com` URL that stays active while your laptop and command stay running.
