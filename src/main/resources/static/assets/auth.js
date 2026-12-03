'use strict';
const loginForm=document.getElementById('login-form');
const registerForm=document.getElementById('register-form');
const message=document.getElementById('message');
function showMessage(text,success=false){message.textContent=text;message.classList.toggle('success',success);message.hidden=false;if(!success)message.focus();}
function busy(form,on){
  const button=form.querySelector('button[type=submit]');
  button.dataset.idleLabel ||= button.textContent;
  button.disabled=on;
  form.setAttribute('aria-busy',String(on));
  button.textContent=on?(form===loginForm?'Signing in…':'Creating account…'):button.dataset.idleLabel;
  button.classList.toggle('auth-busy',on);
}
document.querySelectorAll('.password-toggle').forEach(button=>{
  const input=document.getElementById(button.getAttribute('aria-controls'));
  const name=input.name==='confirmPassword'?'confirmation password':'password';
  button.addEventListener('click',()=>{
    const visible=input.type==='password';
    input.type=visible?'text':'password';
    button.textContent=visible?'Hide':'Show';
    button.setAttribute('aria-pressed',String(visible));
    button.setAttribute('aria-label',`${visible?'Hide':'Show'} ${name}`);
  });
});
if(loginForm){
  if(new URLSearchParams(location.search).get('registered')==='1') showMessage('Account created. Sign in with your new username and password.',true);
  // An existing authenticated session should go to the dashboard.
  api('/api/users/me').then(account=>{if(account?.role) location.replace('/dashboard.html');}).catch(()=>{});
  loginForm.addEventListener('submit',async event=>{
    event.preventDefault(); message.hidden=true; busy(loginForm,true);
    const data=new FormData(loginForm);
    try{await api('/api/auth/login',{method:'POST',body:{username:String(data.get('username')).trim(),password:data.get('password')}});location.replace('/dashboard.html');}
    catch(error){showMessage(error.message);busy(loginForm,false);}
  });
}
if(registerForm){
  const type=document.getElementById('account-type');
  const worker=document.getElementById('worker-fields');
  const company=document.getElementById('company-fields');
  const update=()=>{const isWorker=type.value==='worker';worker.hidden=worker.disabled=!isWorker;company.hidden=company.disabled=isWorker;};
  type.addEventListener('change',update);update();
  let registrationCompleted=false;
  function resetRegistration(){
    registerForm.reset();
    update();
    registerForm.querySelectorAll('.password-toggle').forEach(button=>{
      const input=document.getElementById(button.getAttribute('aria-controls'));
      input.type='password';
      button.textContent='Show';
      button.setAttribute('aria-pressed','false');
      button.setAttribute('aria-label',input.name==='confirmPassword'?'Show confirmation password':'Show password');
    });
    message.hidden=true;
    busy(registerForm,false);
  }
  // Clear a completed form if restored from the browser's back/forward cache.
  window.addEventListener('pageshow',()=>{
    if(registrationCompleted) resetRegistration();
  });
  registerForm.addEventListener('submit',async event=>{
    event.preventDefault();message.hidden=true;registrationCompleted=false;
    const data=Object.fromEntries(new FormData(registerForm));
    const {accountType,password,confirmPassword,...fields}=data;
    if(password!==confirmPassword){showMessage('Passwords do not match.');return;}
    if(new TextEncoder().encode(password).length>72){showMessage('Password exceeds 72 UTF-8 bytes.');return;}
    const payload=Object.fromEntries(Object.entries(fields).map(([k,v])=>[k,v.trim()]));payload.password=password;
    busy(registerForm,true);
    try{
      await api(`/api/auth/register/${accountType}`,{method:'POST',body:payload});
      registrationCompleted=true;
      resetRegistration();
      location.replace('/?registered=1');
    }
    catch(error){showMessage(error.message);busy(registerForm,false);}
  });
}
