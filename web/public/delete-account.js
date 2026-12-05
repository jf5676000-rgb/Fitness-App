/* La demande ouvre un brouillon d'e-mail : rien n'est transmis sans action explicite. */
(function () {
  var form = document.getElementById("delete-form");
  if (!form) return;
  var status = document.getElementById("status");

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    var email = form.email.value.trim();
    var reason = (form.reason && form.reason.value.trim()) || "";
    var valid = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email);

    if (!valid) {
      status.className = "status err";
      status.textContent = "Indiquez une adresse e-mail valide, par exemple camille@pulsefit.app.";
      form.email.focus();
      return;
    }

    var body = [
      "Bonjour,",
      "",
      "Je souhaite supprimer mon compte PulseFit et toutes les données associées.",
      "",
      "Adresse du compte : " + email,
      reason ? "Précision : " + reason : "",
      "",
      "Merci.",
    ].join("\n");

    var link =
      "mailto:privacy@pulsefit.app?subject=" +
      encodeURIComponent("Suppression de compte") +
      "&body=" +
      encodeURIComponent(body);

    status.className = "status ok";
    status.textContent =
      "Votre messagerie va s'ouvrir avec un message prérempli. Envoyez-le pour finaliser la demande.";
    window.location.href = link;
  });
})();
