(function () {
  "use strict";
  // Set by formatic-display-condition.js on controls of hidden fields.
  var HIDDEN = "data-formatic-condition-disabled";
  // Set here on a detail disabled because its master is empty.
  var EMPTY_MASTER = "data-formatic-dependent-disabled";
  function selection(select) {
    return Array.prototype.map.call(select.selectedOptions, function (option) { return option.value; }).join("\n");
  }
  function bind(child) {
    if (child.getAttribute("data-formatic-bound")) return;
    var form = child.form;
    var parent = form && form.elements.namedItem(child.getAttribute("data-formatic-depends-on"));
    if (!parent || parent.tagName !== "SELECT") return;
    child.setAttribute("data-formatic-bound", "true");
    var initiallyDisabled = child.disabled && !child.hasAttribute(HIDDEN);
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
      var empty = master === "";
      if (empty && !initiallyDisabled) child.setAttribute(EMPTY_MASTER, "true");
      else child.removeAttribute(EMPTY_MASTER);
      child.disabled = initiallyDisabled || empty || child.hasAttribute(HIDDEN);
    }
    parent.addEventListener("change", function () {
      Array.prototype.forEach.call(child.options, function (option) { option.selected = false; });
      refresh();
      if (!child.multiple && child.options.length) child.selectedIndex = 0;
      child.dispatchEvent(new Event("change", { bubbles: true }));
    });
    form.addEventListener("reset", function () { setTimeout(refresh, 0); });
    // A master hidden by a display condition counts as empty.
    form.addEventListener("formatic:visibility", function () {
      var before = selection(child);
      refresh();
      if (selection(child) !== before) child.dispatchEvent(new Event("change", { bubbles: true }));
    });
    refresh();
  }
  Array.prototype.forEach.call(document.querySelectorAll("select[data-formatic-depends-on]"), bind);
})();
