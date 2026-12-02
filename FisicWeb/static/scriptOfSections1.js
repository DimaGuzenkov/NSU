$(function() {
  let socket = io();


  // Если есть соединение запрашивает функцию sendSections
  socket.on("connect", function() {
    socket.emit("sendSections");
  });


  // Получает название разделов
  socket.on("outputOfSections", function(taskNames) {

    // Каждый раздел передаёт в шаблон
    for (let section of Object.keys(taskNames)) {
      // Создаёт раскрывающийся список
      $("#template").tmpl({"section":section, "id":section[0]}).appendTo("#list");
      // Заполняет список
      $("#template1").tmpl(taskNames[section]).appendTo("#"+section[0]);
    };

    // Анимация раскрытия списка
    $("#list > li").click(function(){
      $(this).children("ul").slideToggle();
      event.stopPropagation();
    });

    // Отправка выбранного списка на сервер
    $(".list").click(function(){
      $("#kostul").val($(this).text());
      $("#hidden").submit(); 
    });
    
  });


});