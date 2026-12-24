$(function(){
	let authForm = $('#authForm');
	let submitFlag = { email : '', isAuth : false };
	
	// 결과 표시
	let showResult = function(isAuth, message){
		submitFlag.isAuth = isAuth;
		$('.resultMessage').text(message).css('color', isAuth ? 'green' : 'red');
		$('.checkInput').toggleClass('border-success', isAuth)
			.toggleClass('border-danger', !isAuth);
	}
	
	// 인증번호 요청 : 인증번호는 서버에만 저장되고 브라우저로 오지 않는다
	$('#mailCheckBtn').click(function() {
		let email = $('#email').val();
		$.ajax({
			type : 'post', 
			url : `${ctxPath}/mailCheck`, 
			data : {email : email},
			success : function(message){
				submitFlag.email = email;
				submitFlag.isAuth = false;
				$('.resultMessage').text('');
				$('.checkInput').attr('disabled',false).val('').focus();
				alert(message);
			},
			error : function(xhr){
				alert(xhr.responseText || '인증번호를 보내지 못했습니다.');
			}
		});
	});
	
	// 6자리를 모두 입력하면 서버에서 확인
	$('.checkInput').on('input',function(){
		let code = $(this).val();
		if(code.length != 6) {
			submitFlag.isAuth = false;
			return;
		}
		$.ajax({
			type : 'post',
			url : `${ctxPath}/mailCheck/verify`,
			data : {code : code},
			success : function(result){
				showResult(result, result ? '인증되었습니다.' 
					: '인증번호가 일치하지 않습니다. 5번 틀리거나 10분이 지나면 다시 요청하세요.');
			}
		});
	});
	
	// 다음 단계로 
	$('.nextBtn').click(function(){
		if(!submitFlag.isAuth){
			alert('인증되지 않았습니다.')
			return;
		}
		$('#email').val(submitFlag.email);
		authForm.submit();
	})
});
