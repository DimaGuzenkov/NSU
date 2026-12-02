$(function(){
	let MQ = MathQuill.getInterface(2);
	let mathfield = MQ.MathField($("#answer")[0])
	let socket = io();
	$("#submit").click(function(){
		let params = new URLSearchParams(document.location.search);
		let idt = params.get("idt");
		socket.emit("Examination", mathfield.latex(), idt);
	});
	$("#answer").keypress(function(event) {
		if (event.which == 13) {
			$("#submit").click()
		}
	});
	socket.on("examination", function(conclusion){
		if (conclusion){
			$("#concl").html("<h3>Верно!</h3>");
			$("#answer").css("background-color", "lightgreen");
		} else {
			$("#concl").html("<h3>Не верно!</h3>");
			$("#answer").css("background-color", "red");
		}
	});
})