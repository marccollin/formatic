(function () {
  "use strict";
  var CONTROLS = "input, select, textarea, button";
  var MARK = "data-formatic-condition-disabled";
  // Set by formatic-dependent-select.js on a detail select whose master is empty.
  var EMPTY_MASTER = "data-formatic-dependent-disabled";

  function parse(expression) {
    var match = /^\s*(!)?\s*([^!=\s]+)\s*(?:(!=|=)(.*))?$/.exec(expression);
    if (!match) return null;
    return {
      negated: !!match[1],
      field: match[2],
      operator: match[3] || null,
      values: match[3] ? match[4].split(",").map(function (value) { return value.trim(); }) : []
    };
  }

  function submittedValues(form, name) {
    var item = form.elements.namedItem(name);
    if (!item) return [];
    var elements = item.tagName ? [item] : Array.prototype.slice.call(item);
    var visible = elements.filter(function (element) { return element.type !== "hidden"; });
    if (visible.length) elements = visible;
    var values = [];
    elements.forEach(function (element) {
      if (element.hasAttribute(MARK)) return;
      if (element.type === "checkbox" || element.type === "radio") {
        if (element.checked) values.push(element.value);
      } else if (element.tagName === "SELECT") {
        Array.prototype.forEach.call(element.selectedOptions, function (option) {
          if (option.value !== "") values.push(option.value);
        });
      } else if (element.value !== "") {
        values.push(element.value);
      }
    });
    return values;
  }

  function matches(condition, values) {
    if (!condition.operator) return condition.negated ? values.length === 0 : values.length > 0;
    var found = values.some(function (value) { return condition.values.indexOf(value) >= 0; });
    return condition.operator === "=" ? found : !found;
  }

  function controlsOf(wrapper) {
    return wrapper.matches(CONTROLS) ? [wrapper] : Array.prototype.slice.call(wrapper.querySelectorAll(CONTROLS));
  }

  function setVisible(wrapper, visible) {
    if (!wrapper.hasAttribute("data-formatic-display")) {
      wrapper.setAttribute("data-formatic-display", wrapper.style.display);
    }
    wrapper.style.display = visible ? wrapper.getAttribute("data-formatic-display") : "none";
    controlsOf(wrapper).forEach(function (control) {
      if (!visible && !control.hasAttribute(MARK)
          && (!control.disabled || control.hasAttribute(EMPTY_MASTER))) {
        control.disabled = true;
        control.setAttribute(MARK, "true");
      } else if (visible && control.hasAttribute(MARK)) {
        control.removeAttribute(MARK);
        control.disabled = control.hasAttribute(EMPTY_MASTER);
      }
    });
  }

  function refresh(form) {
    var wrappers = Array.prototype.filter.call(form.querySelectorAll("[data-formatic-display-condition]"),
      function (wrapper) { return wrapper.closest("form") === form; });
    var anyChange = false;
    // Chained conditions settle in at most one pass per conditional field.
    for (var pass = 0; pass <= wrappers.length; pass++) {
      var changed = false;
      wrappers.forEach(function (wrapper) {
        var condition = parse(wrapper.getAttribute("data-formatic-display-condition"));
        if (!condition) return;
        var visible = matches(condition, submittedValues(form, condition.field));
        var hidden = wrapper.style.display === "none";
        if (visible === hidden || !wrapper.hasAttribute("data-formatic-display")) {
          setVisible(wrapper, visible);
          changed = true;
          anyChange = true;
        }
      });
      if (!changed) break;
    }
    refreshGroups(form);
    // Lets dependent selects refilter when their master is shown or hidden.
    if (anyChange) form.dispatchEvent(new CustomEvent("formatic:visibility"));
  }

  // Hides a field group (fieldset) while every field it contains is hidden by its condition.
  function refreshGroups(form) {
    Array.prototype.forEach.call(form.querySelectorAll("[data-formatic-group]"), function (group) {
      if (group.closest("form") !== form) return;
      var controls = Array.prototype.filter.call(group.querySelectorAll(CONTROLS),
        function (control) { return control.type !== "hidden"; });
      if (!controls.length) return;
      var allHidden = controls.every(function (control) {
        var wrapper = control.closest("[data-formatic-display-condition]");
        return wrapper !== null && group.contains(wrapper) && wrapper.style.display === "none";
      });
      if (!group.hasAttribute("data-formatic-display")) {
        group.setAttribute("data-formatic-display", group.style.display);
      }
      group.style.display = allHidden ? "none" : group.getAttribute("data-formatic-display");
    });
  }

  Array.prototype.forEach.call(document.querySelectorAll("form"), function (form) {
    if (form.getAttribute("data-formatic-conditions-bound")) return;
    if (!form.querySelector("[data-formatic-display-condition]")) return;
    form.setAttribute("data-formatic-conditions-bound", "true");
    var update = function () { refresh(form); };
    form.addEventListener("change", update);
    form.addEventListener("input", update);
    form.addEventListener("reset", function () { setTimeout(update, 0); });
    update();
  });
})();
