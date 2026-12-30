(function () {
  function apply() {
    var marker = document.querySelector(".emotional-jenkins[data-image]");
    var panel = document.getElementById("side-panel");
    var history = document.querySelector(".emotional-jenkins-history");
    if (!panel || panel.querySelector(".emotional-jenkins-figure")) {
      return;
    }
    if (!marker) {
      if (history) {
        panel.appendChild(history);
        history.hidden = false;
      }
      return;
    }
    var img = document.createElement("img");
    img.className = "emotional-jenkins-figure";
    function showMood(altText, image) {
      img.src = image;
      img.alt = altText;
      img.title = img.alt;
    }

    function pollMood() {
      var request = new XMLHttpRequest();
      request.open("GET", marker.dataset.moodUrl);
      request.responseType = "json";
      request.onload = function () {
        var mood = request.response && request.response.data;
        if (request.status !== 200 || !mood) {
          return;
        }
        if (mood.mood === "nervous") {
          setTimeout(pollMood, 3000);
        } else {
          showMood(mood.altText, new URL(mood.imageFileName, img.src).href);
        }
      };
      request.send();
    }

    showMood(marker.dataset.altText, marker.dataset.image);
    panel.appendChild(img);
    if (history) {
      panel.appendChild(history);
      history.hidden = false;
    }
    if (marker.dataset.mood === "nervous") {
      setTimeout(pollMood, 3000);
    }
  }
  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", apply);
  } else {
    apply();
  }
})();
