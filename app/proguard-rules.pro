# Keep JNI bridge methods called from native libberafall_llama.so
-keep class dev.ankanbera.berafall.engine.llm.LlamaCppBridge { *; }
-keep class dev.ankanbera.berafall.core.model.** { *; }
