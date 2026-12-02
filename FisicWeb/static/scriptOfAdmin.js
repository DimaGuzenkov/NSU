let suggest_count = 0;
let suggest_selected = 0;
let input = "";
<style type="text/css">
	.search_area{
			width: 350px;
			margin: 0px;
			position: relative;
		}

		#searchForm{
			width:200px;
			padding:2px;
			margin:1px;
			border:1px solid #000;
		}

		#searchArea{
			display:none;
			width: 350px;
			background-color: rgb(80, 80, 114);
			color: rgb(255, 227, 189);
			-moz-opacity: 0.95;
			opacity: 0.95;
			-ms-filter:"progid:DXImageTransform.Microsoft.Alpha"(Opacity=95);
			filter: progid:DXImageTransform.Microsoft.Alpha(opacity=95);
			filter:alpha(opacity=95);
			z-index:999;
/*			position: absolute;*/
			top: 24px; left: 0px;
		}

		#searchArea .advice_variant{
			cursor: pointer;
			padding: 5px;
			text-align: left;
		}
		#searchArea .advice_variant:hover{
			color:#FEFFBD;
			background-color:#818187;
		}
		#searchArea .active{
			cursor: pointer;
			padding: 5px;
			color:#FEFFBD;
			background-color:#818187;
		}
</style>
$(function() {
	let socket = io();


	$("#searchForm").keyup(function(I) {
		switch(I.keyCode) {
			case 13:
			case 38:
			case 40:
				break;

			default:
				if ($(this).val().length >= 2) {
					input = $(this).val();
					socket.emit("liveSearching", input);
					socket.on("liveSearch", function(list) {
						
						// , id: list[i][0], section: list[i][3], grade: list[i][2]
						suggest_count = list.length
						if (suggest_count > 0){
							$("#searchArea").html("").show();
							for (let i=0; i<Math.min(suggest_count, 10); i++) {
								$("#template").tmpl({task: list[i][1]}).appendTo("#searchArea");
							}
							// editList(list);
						}
					})
				}
			break;
		}
	});

	$("#searchForm").keydown(function(I){
		switch(I.keyCode) {
			case 13:
				$("#searchArea").hide();
				return false;
			break;

		case 38:
		case 40:
			I.preventDefault();
			key_activate(I.keyCode - 39);			

		}
	})
	$('.advice_variant').on('click',function(){
		// ставим текст в input поиска
		$('#searchForm').val($(this).text());
		// прячем слой подсказки
		$('#searchArea').fadeOut(350).html('');
	});

	// если кликаем в любом месте сайта, нужно спрятать подсказку
	$('html').click(function(){
		$('#searchArea').hide();
	});
	// если кликаем на поле input и есть пункты подсказки, то показываем скрытый слой
	$('#searchForm').click(function(event){
		//alert(suggest_count);
		if(suggest_count)
			$('#searchArea').show();
		event.stopPropagation();
	});
})

function key_activate(n){
	$('#searchArea div').eq(suggest_selected-1).removeClass('active');

	if(n == 1 && suggest_selected < suggest_count){
		suggest_selected++;
	}else if(n == -1 && suggest_selected > 0){
		suggest_selected--;
	}

	if( suggest_selected > 0){
		$('#searchArea div').eq(suggest_selected-1).addClass('active');
		$("#searchForm").val( $('#searchArea div').eq(suggest_selected-1).text() );
	} else {
		$("#searchForm").val( input );
	}
}