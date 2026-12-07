// WorkSphere - minimal progressive enhancement.
// Loaded as an external file so the strict CSP (script-src 'self') is satisfied;
// no inline event handlers are used anywhere in the templates.
(function () {
    "use strict";

    // Confirm before any destructive form submit (elements with class "js-confirm").
    document.addEventListener("submit", function (event) {
        var form = event.target;
        if (form.classList && form.classList.contains("js-confirm")) {
            var message = form.getAttribute("data-confirm") || "Are you sure?";
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        }
    });

    // Auto-submit the filter form when a dropdown changes (progressive enhancement;
    // the form still works via its Search button without JS).
    document.querySelectorAll("[data-autosubmit]").forEach(function (el) {
        el.addEventListener("change", function () {
            var form = el.closest("form");
            if (form) {
                form.submit();
            }
        });
    });
})();
