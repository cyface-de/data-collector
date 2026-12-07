<#import "template.ftl" as layout>
<#import "user-profile-commons.ftl" as userProfileCommons>
<@layout.registrationLayout displayMessage=messagesPerField.exists('global') displayRequiredFields=true; section>
    <#if section = "header">
        ${msg("loginIdpReviewProfileTitle")}
    <#elseif section = "form">
        <form id="kc-idp-review-profile-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">

            <#-- CY-6909: the first login with Google or Apple hides `municipality` as register.ftl does (CY-6710) -->
            <#assign hiddenAttrs = ["municipality"]>

            <@userProfileCommons.userProfileFormFields; callback, attribute>
                <#if callback = "beforeField">
                    <#if hiddenAttrs?seq_contains(attribute.name)>
                        <div style="display:none">
                    </#if>
                </#if>
                <#if callback = "afterField">
                    <#if hiddenAttrs?seq_contains(attribute.name)>
                        </div>
                    </#if>
                </#if>
            </@userProfileCommons.userProfileFormFields>

            <div class="${properties.kcFormGroupClass!}">
                <div id="kc-form-options" class="${properties.kcFormOptionsClass!}">
                    <div class="${properties.kcFormOptionsWrapperClass!}">
                    </div>
                </div>

                <div id="kc-form-buttons" class="${properties.kcFormButtonsClass!}">
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" type="submit" value="${msg("doSubmit")}" />
                </div>
            </div>
        </form>

        <script>
            // CY-6909: the default value of the hidden field `municipality`
            (function () {
                var municipality = document.getElementById('municipality');
                if (municipality && !municipality.value) {
                    municipality.value = 'NONE';
                }
            })();
        </script>
    </#if>
</@layout.registrationLayout>
