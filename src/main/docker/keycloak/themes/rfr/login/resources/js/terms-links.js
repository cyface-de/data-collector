// Opens the links of the terms text (privacy policy) in a new tab, also the email links, as
// on the website. Keycloak removes the `target` attribute from the text (`kcSanitize`), so a
// link would replace the registration form or the terms page, and the user would lose the input.
document.addEventListener('DOMContentLoaded', function () {
  // The terms text on the registration page
  var selector = '#kc-registration-terms-text a[href]'
  // The terms text on the terms page, which has the button to accept (`kcContentWrapperClass`)
  if (document.getElementById('kc-accept')) {
    selector += ', .pf-v5-c-content a[href]'
  }
  document.querySelectorAll(selector).forEach(function (link) {
    link.target = '_blank'
    link.rel = 'noopener noreferrer'
  })
})
