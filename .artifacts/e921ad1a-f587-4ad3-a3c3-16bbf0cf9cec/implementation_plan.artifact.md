# Fix callOllama Function and Ollama Integration

The `callOllama` function in `LanguageRepository.kt` is currently broken because it attempts to access a `choices` field on the `OllamaResponse` object, which does not exist in the native Ollama API response format. Additionally, the `OllamaResponse` data class in `ApiClient.kt` needs to be consistent with the targeted API endpoint.

## Proposed Changes

### [app](file:///Users/zou/prj/lingua/app)

#### [MODIFY] [ApiClient.kt](file:///Users/zou/prj/lingua/app/src/main/java/com/example/data/api/ApiClient.kt)
- Ensure `OllamaResponse` matches the native Ollama `/api/chat` response structure (which uses a `message` field instead of `choices`).

#### [MODIFY] [LanguageRepository.kt](file:///Users/zou/prj/lingua/app/src/main/java/com/example/data/repository/LanguageRepository.kt)
- Update `callOllama` to access `body?.message?.content` instead of `body?.choices`.
- Explicitly set `stream = false` in the `OllamaRequest` to ensure the API returns a complete response rather than a stream.
- Update the error logging to correctly reference Ollama instead of OpenAI.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:assembleDebug` to ensure code compiles.
- (Optional) If an Ollama instance is available, manual verification of the chat functionality.

### Manual Verification
- Verify that selecting "Ollama" as a provider in the app settings works as expected (requires a running Ollama instance at the configured URL).
