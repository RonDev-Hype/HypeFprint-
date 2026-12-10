# HypeFprint

Hype fingerprint button for the HyperOS lock screen. Needs Shizuku (no root). No internet permission, no data collected.

## Build the APK (GitHub Actions)
1. Create a new GitHub repository.
2. Upload everything inside this folder to the repo root (keep the `.github/workflows/build-apk.yml` path).
3. Open the **Actions** tab. The build starts on push (or run **Build HypeFprint APK** manually). It takes about 2-4 minutes.
4. When it finishes, download **HypeFprint-APK** (the APK) and **HypeFprint-Build-Logs** (the build log) from the run page.

## First run on the phone
1. Install and start Shizuku (wireless debugging, no root).
2. Open HypeFprint, tap **One-tap setup**, allow Shizuku permission.
3. Turn on **Hype Fingerprint** and lock your phone.
