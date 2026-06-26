window.addEventListener('DOMContentLoaded', function () {
    const links = document.querySelectorAll('nav a');
    links.forEach(link => {
        if (link.href === window.location.href) {
            link.style.fontWeight = '700';
            link.style.color = '#1167b1';
        }
    });
});
