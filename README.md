# 55N Client

Minecraft Java 1.21.11 · Fabric · JDK 21 · Yarn mappings

## Derleme
1. Fabric örnek mod şablonundan (https://github.com/FabricMC/fabric-example-mod) `gradlew`, `gradlew.bat`
   ve `gradle/wrapper/gradle-wrapper.jar` dosyalarını bu klasöre kopyalayın
   (`gradle-wrapper.properties` Gradle 9.2.1'e ayarlı).
2. JDK 21 ile: `./gradlew build` (Windows: `gradlew.bat build`)
3. Çıktı: `build/libs/55N-Client.jar`
4. Test: `./gradlew runClient`

## Kurulum
`55N-Client.jar` dosyasını, Fabric Loader 0.18+ ve Fabric API (1.21.11) yüklü `mods/` klasörüne koyun.

## Mevcut modüller
- ClickGUI (varsayılan tuş: Sağ Shift): kategori, arama, aç/kapat, ayarlar, tuş atama, profiller
- Sprint (Movement)

Config: `.minecraft/config/n55client/profiles/<profil>.json`
