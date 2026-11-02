# ProGuard Rules for SBAI Backend
# Keep Spring Boot annotations and reflection-dependent classes

# Keep Spring application entry point
-keep class ai.businessintelligence.SbaiApplication { *; }

# Keep all controllers (REST endpoints)
-keep class ai.businessintelligence.**.controller.** { *; }

# Keep all entities (JPA/Jackson serialization)
-keep class ai.businessintelligence.**.entity.** { *; }

# Keep all service interfaces
-keep interface ai.businessintelligence.**.service.** { *; }

# Keep Spring annotations
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes Exceptions
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# Keep Spring Data / JPA
-keep class org.springframework.** { *; }
-keep class org.hibernate.** { *; }

# Keep Jackson serialization
-keep class com.fasterxml.jackson.** { *; }
-keepclassmembers class * {
    @com.fasterxml.jackson.annotation.JsonProperty <fields>;
    @com.fasterxml.jackson.annotation.JsonIgnore <fields>;
}

# Keep Druid datasource
-keep class com.alibaba.druid.** { *; }

# Keep JDBC drivers
-keep class com.mysql.** { *; }
-keep class com.dm.** { *; }
-keep class com.kingbase8.** { *; }
-keep class com.gbase.** { *; }

# Keep JWT
-keep class io.jsonwebtoken.** { *; }

# Keep Apache POI (Excel import)
-keep class org.apache.poi.** { *; }

# Keep datasource SPI classes
-keep class ai.businessintelligence.datasource.** { *; }

# Keep logging
-keep class org.slf4j.** { *; }
-keep class ch.qos.logback.** { *; }

# Optimization
-optimizations !code/simplification/variable
-optimizationpasses 3
-allowaccessmodification
-repackageclasses ''
