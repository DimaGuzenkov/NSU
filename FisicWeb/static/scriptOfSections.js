$(function() {
  let socket = io();


  // Если есть соединение запрашивает функцию sendSections
  socket.on("connect", function() {
    socket.emit("sendSections");
  });
  console.log($("#list"))
  $("#template1").tmpl({list: "taskNames[i][1]", id: "taskNames[i][0]"}).appendTo("#list");
  // Получает название разделов
  socket.on("outputOfSections", function(taskNames) {
    $("#list > div").remove();
    // Каждый раздел передаёт в шаблон
    for (let i=0; i<taskNames.length; i++) {
      // Заполняет список
      $("#template1").tmpl({list: taskNames[i][1], id: taskNames[i][0]}).appendTo("#list");
    };

  });


});