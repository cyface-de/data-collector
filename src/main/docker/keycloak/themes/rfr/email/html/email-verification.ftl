<#include "logo-url.ftl">
<#import "template.ftl" as layout>
<@layout.emailLayout logoUrl=cyfaceLogoUrl>
${kcSanitize(msg("emailVerificationBodyHtml",link, linkExpiration, realmName, linkExpirationFormatter(linkExpiration)))?no_esc}
</@layout.emailLayout>
