(() => {
    const dialog = document.getElementById("alliance-invite-qr");
    const image = document.getElementById("alliance-invite-qr-image");
    const link = document.getElementById("alliance-invite-qr-link");
    const failure = document.getElementById("alliance-invite-qr-error");

    new MutationObserver(() => {
        const value = dialog.getAttribute("data-url");
        if (!value) return;
        try {
            const url = new URL(value);
            if (url.origin !== window.location.origin || !["http:", "https:"].includes(url.protocol)) {
                return;
            }
            link.href = url.href;
            link.textContent = url.href;
            const qr = window.qrcode(0, "M");
            qr.addData(url.href);
            qr.make();
            image.src = qr.createDataURL(5);
            image.hidden = false;
            failure.hidden = true;
        } catch (_) {
            image.hidden = true;
            failure.hidden = false;
        }
        if (!dialog.open) dialog.showModal();
    }).observe(dialog, { attributes: true, attributeFilter: ["data-url"] });

    dialog.addEventListener("close", () => dialog.removeAttribute("data-url"));
})();
