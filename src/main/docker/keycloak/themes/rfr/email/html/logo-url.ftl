<#-- Derive the logo URL from the Keycloak action link hostname. -->
<#if link?? && (link?contains("localhost") || link?contains("127.0.0.1"))>
    <#assign cyfaceLogoUrl = "http://localhost:3000/email/logo_easy-riding.png">
<#elseif link?? && link?contains("s1-a")>
    <#assign cyfaceLogoUrl = "https://staging.cyface.de/email/logo_easy-riding.png">
<#else>
    <#assign cyfaceLogoUrl = "https://cyface.de/email/logo_easy-riding.png">
</#if>
