# kotlinx.serialization: модели API читаются через сгенерированные сериализаторы
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ru.wbsurf.club.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ru.wbsurf.club.**$$serializer { *; }
# Retrofit-интерфейсы
-keep,allowobfuscation interface ru.wbsurf.club.data.ClubApi
-keepattributes Signature, Exceptions
