$(function() {
	let socket = io();


	// Если есть соединение, запрашивает процедуру sendTasks
	socket.on("connect", function(){
		socket.emit("sendTasks");
	});


	socket.on("outputOfTasks", function(taskNames) {

	    // Каждый раздел передаёт в шаблон
	    for (let task of taskNames) {
	    	if ($("#"+ task[0]).length == 0) {
	      		// Создаёт раскрывающийся список
	      		$("#template").tmpl({"section":task[0], "id":task[0]}).appendTo("#list");
	  		};
	      	// Заполняет список
	      	$("#template1").tmpl({name: task[1], id: task[2]}).appendTo("#"+task[0]);
	    };

	    // Анимация раскрытия списка
	    $("#list > li").click(function(event){
	      $(this).children("ul").slideToggle();
	      event.stopPropagation();
	    });

	    // Отправка выбранного списка на сервер
	    $(".but").click(function() {

			$("#kostul").val($(this).children($("h5")).text());
			$("#hidden").submit(); 
	    });
	    
	  });

});