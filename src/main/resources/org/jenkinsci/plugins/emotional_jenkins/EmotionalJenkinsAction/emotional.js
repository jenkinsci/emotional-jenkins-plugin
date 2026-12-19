(function () {
  function apply() {
    var marker = document.querySelector(".emotional-jenkins[data-image]");
    var panel = document.getElementById("side-panel");
    if (!marker || !panel || panel.querySelector(".emotional-jenkins-figure")) {
      return;
    }
    var img = document.createElement("img");
    img.className = "emotional-jenkins-figure";
    function showMood(mood, image) {
      img.src = image;
      img.alt = "Mr. Jenkins is " + mood;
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
          showMood(mood.mood, new URL(mood.imageFileName, img.src).href);
        }
      };
      request.send();
    }

    showMood(marker.dataset.mood, marker.dataset.image);
    panel.appendChild(img);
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
