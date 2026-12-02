let MQ = MathQuill.getInterface(2);
let l = true
const math = [["\\sqrt{}", "\\sqrt{x}"],
			["\\sqrt[3]{}", "\\sqrt[3]{x}"],
			["\\sqrt[]{}", "\\sqrt[n]{x}"],
			["\\log_{}\\left(\\right)", "\\log_{a}x"],
			["\\ln\\left(\\right)", "\\ln x"],
			["{a}^{}", "a^x"],
			["\\left(\\right)", "(   )"],
			["+", "+"], ["-", "-"], ["\\cdot", "*"],
			["\\frac{}{}", "\\frac{a}{b}"],
			["\\sin\\left(\\right)", "\\sin x"]]
const cons = [["\\pi", "\\pi"],
				["\\epsilon_0", "\\epsilon_0"]]
$(function() {
	let socket = io();
	if ($("#id").val() != "") socket.emit("edit", $("#id").val());
	else tmpl1();

	$("#plus").click(function(event) {
		event.preventDefault()
		tmpl1()
	})

	$("#minus").click(function() {
		if ($("li").length > 1) {
			$("li").get(-1).remove();
		} else alert("Должна быть хотя бы одна переменная")
	})

	$("#rest").on("click",function(ev) {
		let variables = getvar();
		console.log(variables)
		if (!variables) {
			return 0;
		}
		$("#variables").val(variables);
		if ($("#id").val()==""){
			socket.emit("checkTask", $("#name").val(), $(".text").val());
			socket.on("checkTask", function(check){
				if (check) {
					$("#form").submit();
				}
			})
		} else $("#form").submit();
	})


	$("#edvar").click(function(){
		let l = true
		let obj = $("[name=text]");
        let i = obj[0].selectionStart;
        let j = obj[0].selectionEnd;
        obj.val(obj.val().slice(0,i)+"\\(" +obj.val().slice(i,j) + "\\)"+obj.val().slice(j));
        obj.focus();
        i+=2
        j+=2
        obj[0].setSelectionRange(j, j);
        $("[name=text]").on("input", function(event){
        	if (l) {
        	if (event["originalEvent"]["data"]) j++
        	else j--
        	if (obj[0].selectionStart<=i) {
        		l=false
        		tmpl1(obj.val().slice(i+1, j))
        	} else if (obj[0].selectionStart>j) {
        		l=false
        		tmpl1(obj.val().slice(i, j-1))
        	}
        }
        })
	})


	$("[name=text]").on("input", function(){
		this.style.height = '78px';
    	this.style.height = this.scrollHeight + 'px';
	})

	$("body").on("click", ".knew", function(ev){
		$(this).parent().remove();
	})


	$("body").on("click", ".knew2", function(event){
		let a = []
		let f = this.parentElement.parentElement
		for (let i of f.children){
			if (!MQ.MathField(i.children[4]).latex() && MQ.MathField(i.children[0]).latex()) a.push(MQ.MathField(i.children[0]).latex())
		}
		socket.emit("many", a, MQ.MathField(this.parentElement.children[0]).latex(), MQ.MathField(this.parentElement.children[4]).latex())
	})


	socket.on("many", function(forms){
		let obj = $("#var").children()
		for (let i of obj){
			let m = MQ.MathField(i.children[0]).latex()
			if (forms.hasOwnProperty(m)){
				MQ.MathField(i.children[4]).write(forms[m])
			}
		}
		
	})


	socket.on("editTask", function(task) {
		$("#name").val(task["name"]);
		$("#grade").val(task["grade"]);
		$("[name=text]").val(task["text"]);
		$("#section").val(task["sec"]);
		let vari = task["variables"].split(" ");
		for (let i=0; i<vari.length; i+=6) {
			tmpl1(vari[i], vari[i+1], vari[i+2], vari[i+3], vari[i+4], vari[i+5]);
		}
	})

	$("body").on("click", ".knew3", function(){
		let j = []
		$("ul").children().each(function(){
			console.log(this, $(this).children().eq(0))
			let f = MQ.MathField($(this).children().eq(0)[0]).latex()
			j.push([f, f])
		})
		$("[name=friend]").each(function(){
			if ($(this).html()) $(this).html("")
		})
		$(this).nextAll("[name=friend]").html($("#template1").tmpl())
		for (let i=0; i<math.length; i++){
			$("#template2").tmpl({latex: math[i][0], id: i}).appendTo("#tab1")
			MQ.StaticMath($("#"+i)[0]).latex(math[i][1]);
		}
		for (let i=0; i<j.length; i++){
			$("#template2").tmpl({latex: j[i][0], id: i+"2"}).appendTo("#tab2")
			MQ.StaticMath($("#"+i+"2")[0]).latex(j[i][1]);
		}
		for (let i=0; i<cons.length; i++){
			$("#template2").tmpl({latex: cons[i][0], id: i+"3"}).appendTo("#tab3")
			MQ.StaticMath($("#"+i+"3")[0]).latex(cons[i][1]);
		}
		let a = $($(this).prevAll()[2]).height()-$(this).height()
		if (a>0){
		    $(this).nextAll("[name=friend]").children(".tab").css("margin-top", (-8-a)+"px")
		}
	})

	$("body").on("click", ".m", function(){
		let mathfield = MQ.MathField($(this).parents("li").children(".d")[0])
		mathfield.write($(this).val())
		mathfield.focus()
	})

	function tmpl1(a, b, c, d, e, f) {
		$("#template").tmpl({c: c, d: d, f: f}).appendTo("#var");
		if (e==undefined){
			e = ""
		}
		if (a==undefined){
			a = ""
		}
		if (b==undefined){
			b = ""
		}
		let aaa = $("#var").children().get(-1).children
		let mathfield1 = MQ.MathField(aaa[0]).write(a)
		let mathfield2 = MQ.MathField(aaa[1]).write(b)
		let mathfield3 = MQ.MathField(aaa[4]).write(e)
	};
	
	function getvar() {
		let s = "";
		let $li = $("ul").children();
		for (let i=0; i<$li.length; i++){
			let $inp = $li.eq(i).children();
			console.log($inp)
			s+=MQ.MathField($inp.eq(0)[0]).latex()+" "
			s+=MQ.MathField($inp.eq(1)[0]).latex()+" "
			s+=$inp.eq(2).val()+" "
			s+=$inp.eq(3).val()+" "
			s+=MQ.MathField($inp.eq(4)[0]).latex()+" "
			s+=$inp.eq(7).val()+" "
		}
		return s;
	}

	
	// $("body").on("click", "[name=friend]", function(event){
	// 	console.log(event)
	// 	if (!($(event.currentTarget).hasClass("friends")||$(event.currentTarget).hasClass("tablinks")||$(event.currentTarget).hasClass("tabcontent"))){
	// 		console.log($(".friends"))
	// 		$(".friends").html("")
	// 	}
	// 	$(this).prevAll("[name=formula]").focus()
	// })ы
	$("body").on("click", ".tablinks", function(){
		$(".ctab1").each(function(a){
			$(this).removeClass("ctab1")
		})
		$("#"+$(this).val()).addClass("ctab1")
		$(".active").each(function(){
			$(this).removeClass("active")
		})
		$(this).addClass("active")
		let mathfield = MQ.MathField($(this).parents("li").children(".d")[0])
		mathfield.focus()
	})
	
});

// $("body").on("focusin", "[name=formula]", function(){
// 	let mathfield = MQ.MathField(this)
// 	if (l){
		
// 		console.log(this)
// 		$("[name=friend]").each(function(){
// 			if ($(this).html()) $(this).html("")
// 		})
// 		$(this).nextAll("[name=friend]").html($("#template1").tmpl())
// 		for (let i=0; i<math.length; i++){
// 			$("#template2").tmpl({latex: math[i][0], id: i}).appendTo("#tab1")
// 			MQ.StaticMath($("#"+i)[0]).latex(math[i][1]);
// 		}
// 		for (let i=0; i<cons.length; i++){
// 			$("#template2").tmpl({latex: cons[i][0], id: i+"3"}).appendTo("#tab3")
// 			MQ.StaticMath($("#"+i+"3")[0]).latex(cons[i][1]);
// 		}
// 		let a = $($(this).prevAll()[2]).height()-$(this).height()
// 		if (a>0){
// 		 $(this).nextAll("[name=friend]").children(".tab").css("margin-top", (-8-a)+"px")
// 		}
// 	}

// 		$("body").on("click", ".m", function(){
// 			console.log(this)
			
// 			mathfield.write($(this).val())
// 			l = false
// 			// mathfield.focus()
// 			l = true
// 		})
		
	// })
function changeItem() {
        $(".downimg")[0].style.display = 'block';
    }

    function rechangeItem() {
        $(".downimg")[0].style.display = 'none';
    }

    function previewFile() {
        var preview = document.querySelector('img');
        var file    = document.querySelector('input[type=file]').files[0];
        var reader  = new FileReader();

        reader.onloadend = function () {
            preview.src = reader.result;
        }

        if (file) {
            reader.readAsDataURL(file);
        } else {
            preview.src = "";
        }
    }
