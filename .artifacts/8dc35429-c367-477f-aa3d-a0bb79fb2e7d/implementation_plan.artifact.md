# Fix Compilation Error in ChatScreen.kt

The project fails to build due to a type inference error in `ChatScreen.kt` at line 91, and several missing imports that would cause further "Unresolved reference" errors.

## Proposed Changes

### [Component Name] UI Screens

#### [MODIFY] [ChatScreen.kt](file:///Users/zou/prj/lingua/app/src/main/java/com/example/ui/screens/ChatScreen.kt)

- Add missing imports:
    - `android.Manifest`
    - `android.content.pm.PackageManager`
    - `android.widget.Toast`
    - `androidx.activity.result.contract.ActivityResultContracts`
    - `androidx.core.content.ContextCompat`
    - `androidx.compose.foundation.gestures.awaitEachGesture`
    - `androidx.compose.foundation.gestures.awaitFirstDown`
    - `androidx.compose.ui.input.pointer.awaitPointerEvent`
    - `androidx.compose.ui.input.pointer.pointerInput`
- Explicitly specify generic types for `rememberLauncherForActivityResult` to resolve the type inference error:
    ```kotlin
    val permissionLauncher = rememberLauncherForActivityResult<String, Boolean>(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted -> ... }
    ```

## Verification Plan

### Automated Tests
- Run `:app:compileDebugKotlin` to verify the fix.
    ```bash
    ./gradlew :app:compileDebugKotlin
    ```
