# Run GoTogether backend locally

## 1. Requirements
- JDK 17
- PostgreSQL running locally
- PowerShell (Windows)

## 2. Create a local database
Open pgAdmin Query Tool or `psql` and run:

```sql
CREATE DATABASE gotogetherv2;
```

Use the PostgreSQL username/password configured in your `.env`.

## 3. Configure environment
In this folder, copy `.env.example` to `.env`:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and set:
- `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to your local PostgreSQL credentials.
- `APP_JWT_SECRET` to a random local secret of at least 32 characters.
- `CLOUDINARY_URL` to a valid Cloudinary URL. The current source creates a Cloudinary bean unconditionally and will not start without this value.
- EmailJS values if you need OTP emails. Blank values allow startup but OTP email sending will fail until configured.
- Mapbox token if you need intermediate-stop route fare calculations.

Do not copy your production database URL into this file. Use the local database URL shown in `.env.example`.

## 4. Start
Run:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\run-local.ps1
```

The API should be available at `http://localhost:8080`.
Health check: `http://localhost:8080/api/health`.

## Notes
- The `local` profile uses `spring.jpa.hibernate.ddl-auto=update`, so tables are created/updated in `gotogetherv2`. It does not copy production data.
- `.env` is ignored by Git. Do not share it publicly.
- Render continues using the existing `render` profile and `application-render.properties`; this local setup does not change production configuration.

## Changes in this update
- PUT /api/users/me returns a fresh `token` when the email changes (the JWT subject is the email). The app saves it.
- POST /api/users/me/photo (multipart field `photo`) stores a passenger profile photo; `photoUrl` is in GET/PUT /api/users/me.
- Driver photo uploaded as a DRIVER_PHOTO document now also gets a public copy and sets DriverProfile.photoUrl, so ride lists show it.
- Upload limits: 1 MB -> 5 MB (application-local/render.properties + services).
- New column app_users.profile_photo_url is created automatically (ddl-auto=update).
- Not compiled here (no Maven/JDK toolchain available): run `./mvnw -q -DskipTests package` once.

## Changes in this update (v4)
- Passenger location sharing:
  - `PUT /api/rides/{rideId}/passenger-location` (passenger, CONFIRMED/BOARDED bookings, ride SCHEDULED/BOARDING/IN_PROGRESS)
  - `DELETE /api/rides/{rideId}/passenger-location` (passenger stops sharing)
  - `GET /api/rides/{rideId}/passenger-locations` (driver of that ride; only positions newer than 90 seconds)
  - new table `passenger_locations` (created automatically by ddl-auto=update)
- BookingResponse now also returns: rideStatus, driverName, driverPhotoUrl, driverPhoneNumber, vehicleNumber, vehicleModel, passengerPhotoUrl, passengerPhoneNumber, note.
- `DELETE /api/users/me/photo` removes the passenger profile photo.
- Not compiled here (no JDK/Maven available): run `./mvnw -q -DskipTests package` once before deploying.
