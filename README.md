# NeuroCare

NeuroCare is an Android hospital management app for neurological care. It uses Firebase Authentication and Cloud Firestore to provide role-specific dashboards for patients, doctors, nurses, and administrators.

## Features

### Patient
- Browse hospitals and neurological conditions
- View hospital details, doctors, fees, and ratings
- Leave hospital feedback
- Book appointments in available time slots
- Create and view patient records

### Doctor
- View hospital appointments and patient records
- Update patient diagnosis, treatment, status, and visit history
- Assign nursing care tasks
- Manage the hospital queue

### Nurse
- View hospital patients and assigned care tasks
- Update patient vitals and nursing notes
- Track task progress

### Admin
- Add, edit, verify, or remove hospitals
- Verify doctor and nurse accounts
- Assign staff to hospitals
- View hospital activity and analytics
- Seed sample hospitals, staff, patients, appointments, and care tasks

## Tech Stack

- Android SDK 24+
- Java and Kotlin
- AndroidX, AppCompat, RecyclerView, Material Components
- Jetpack Compose dependencies
- Firebase Authentication
- Cloud Firestore
- Gradle Kotlin DSL

## Prerequisites

- Android Studio with SDK 36 installed
- JDK 11 or newer
- A Firebase project
- An Android emulator or physical device

## Firebase Setup

1. Create or open a Firebase project.
2. Register an Android app using the package name:

   ```text
   com.example.neuroapp
   ```

3. Download `google-services.json` and place it at:

   ```text
   app/google-services.json
   ```

4. In Firebase Console, enable **Email/Password** authentication.
5. Create a Cloud Firestore database.
6. Deploy the included `firestore.rules` file from the repository root.

The repository currently includes an `app/google-services.json` configured for project `app-neuroo`. Replace it with configuration for your own Firebase project if you do not want to use that project.

## Run the App

Open the repository root in Android Studio, let Gradle sync, then run the `app` configuration.

From a terminal:

```bash
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Run the unit tests:

```bash
./gradlew test
```

Run the Android instrumentation tests:

```bash
./gradlew connectedAndroidTest
```

## Creating Accounts

The registration screen supports Patient, Doctor, Nurse, and Admin roles.

Doctor and nurse accounts are saved as unverified until an administrator verifies them. Verified staff must also be assigned to a hospital before they can access hospital data.

To test as an admin, register an Admin account. The app and Firestore rules currently permit this for development. Before production use, remove Admin from public registration and create administrators through a trusted Firebase setup process.

## Sample Data

An existing admin can open the Admin dashboard and select **Seed sample data**.

The seed action creates sample:

- Hospitals
- Doctor and nurse profiles
- Patient records
- Appointments
- Nursing care tasks

Seeded doctors and nurses are Firestore profiles and do not have Firebase Authentication accounts. Register a real doctor or nurse account, then verify it from the Admin dashboard to test staff access.

Hospital addresses, phone numbers, and fees in `SeedData.java` include placeholder values and should be replaced with verified facility information.

## Project Structure

```text
app/src/main/java/com/example/neuroapp/   Android activities and Java models
app/src/main/res/layout/                  XML activity and item layouts
app/src/main/res/drawable/                Icons and drawables
app/src/main/res/values/                  Themes, strings, and colors
firestore.rules                           Cloud Firestore security rules
```

## Firestore Collections

- `users/{uid}` - account profile and role
- `hospitals/{hospitalId}` - facility information
- `hospitals/{hospitalId}/feedback/{feedbackId}` - patient reviews
- `patients/{patientUid_hospitalId}` - clinical records
- `appointments/{appointmentId}` - consultations
- `bookedSlots/{slotId}` - reserved appointment slots
- `careTasks/{taskId}` - doctor-to-nurse assignments

## Security Notes

- `firestore.rules` restricts staff records to verified users assigned to the matching hospital.
- Public hospital listing is read-only; admin privileges are required to create or delete hospitals.
- Patient records, appointments, and care tasks use hospital and account ownership checks.
- Review the admin registration warning in `firestore.rules` before deploying publicly.

## Contributing

1. Create a feature branch.
2. Keep changes focused and run the available Gradle tests.
3. Update `README.md` when setup or public behavior changes.
4. Open a pull request with a clear description of the change.
