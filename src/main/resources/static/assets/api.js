'use strict';
window.api = async function(path, {method='GET', body}={}) {
  const headers = {Accept:'application/json'};
  if (!['GET','HEAD','OPTIONS'].includes(method)) {
    const csrf = await fetch('/api/auth/csrf',{credentials:'same-origin',cache:'no-store',headers:{Accept:'application/json'}});
    if (!csrf.ok) throw new Error('Unable to obtain a security token. Refresh the page and try again.');
    const token = await csrf.json();
    if (!token.headerName || !token.token) throw new Error('Invalid security token response.');
    headers[token.headerName] = token.token;
  }
  if (body !== undefined) headers['Content-Type']='application/json';
  const response = await fetch(path,{method,headers,credentials:'same-origin',cache:'no-store',...(body===undefined?{}:{body:JSON.stringify(body)})});
  const raw = await response.text();
  let data=null;
  if(raw){try{data=JSON.parse(raw);}catch{/* Non-JSON error response */}}
  if(!response.ok){
    const fallback={400:'Check the submitted information.',401:'Invalid credentials or session expired.',403:'Access denied or security token expired. Try again.',409:'This record conflicts with existing information.',500:'Server error. Check the Spring Boot terminal.'};
    const error=new Error((typeof data?.message==='string'&&data.message)||fallback[response.status]||`Request failed (${response.status}).`);
    error.status=response.status; throw error;
  }
  return data;
};
