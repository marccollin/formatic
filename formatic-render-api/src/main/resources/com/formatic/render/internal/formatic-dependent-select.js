(function () {
  "use strict";
  function bind(child) {
    if (child.getAttribute("data-formatic-bound")) return;
    var form = child.form;
    var parent = form && form.elements.namedItem(child.getAttribute("data-formatic-depends-on"));
    if (!parent || parent.tagName !== "SELECT") return;
    child.setAttribute("data-formatic-bound", "true");
    var initiallyDisabled = child.disabled;
    var dependent = Array.prototype.filter.call(child.options, function (option) {
      return option.hasAttribute("data-formatic-parent");
    });
    function refresh() {
      var master = parent.disabled ? "" : parent.value;
      dependent.forEach(function (option) {
        var keep = option.getAttribute("data-formatic-parent") === master;
        if (keep && !option.parentNode) {
          child.appendChild(option);
        } else if (!keep && option.parentNode) {
          option.selected = false;
          option.parentNode.removeChild(option);
        }
      });
      child.disabled = initiallyDisabled || master === "";
    }
    parent.addEventListener("change", function () {
      Array.prototype.forEach.call(child.options, function (option) { option.selected = false; });
      refresh();
      if (!child.multiple && child.options.length) child.selectedIndex = 0;
      child.dispatchEvent(new Event("change", { bubbles: true }));
    });
    form.addEventListener("reset", function () { setTimeout(refresh, 0); });
    refresh();
  }
  Array.prototype.forEach.call(document.querySelectorAll("select[data-formatic-depends-on]"), bind);
})();
