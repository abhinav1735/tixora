(() => {
 const API=window.TixoraAPI, $=s=>document.querySelector(s), root=$("#modalRoot");
 let movies=[],shows=[],selectedCity="",selectedMovie=null,selectedShow=null,seats=[],chosen=new Set(),me=readUser(),showsByMovie=new Map();
 const money=v=>new Intl.NumberFormat("en-IN",{style:"currency",currency:"INR"}).format(Number(v||0));
 const date=v=>v?new Date(v).toLocaleDateString("en-IN",{weekday:"short",day:"numeric",month:"short"}):"";
 const time=v=>v?new Date(v).toLocaleTimeString("en-IN",{hour:"numeric",minute:"2-digit"}):"";
 function readUser(){
   // One-time migration of the old shared key, but only when it belongs to a CUSTOMER.
   try{
     let current=JSON.parse(localStorage.getItem("tixora_customer_user")||"null");
     if(current)return current;
     const legacy=JSON.parse(localStorage.getItem("tixora_user")||"null");
     if(legacy?.role==="CUSTOMER" && localStorage.getItem("tixora_token")){
       localStorage.setItem("tixora_customer_user",JSON.stringify(legacy));
       localStorage.setItem("tixora_customer_token",localStorage.getItem("tixora_token"));
       localStorage.removeItem("tixora_user");localStorage.removeItem("tixora_token");
       return legacy;
     }
   }catch{}
   return null;
 }
 function toast(msg,error=false){let el=document.createElement("div");el.className="toast"+(error?" error":"");el.textContent=msg;$("#toastRoot").append(el);setTimeout(()=>el.remove(),3800)}
 function esc(v=""){return String(v).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
 function modal(title,body,wide=false){root.innerHTML=`<div class="modal-backdrop"><section class="modal ${wide?"wide":""}"><div class="modal-head"><h2>${title}</h2><button class="icon-btn" id="closeModal">✕</button></div>${body}</section></div>`;$("#closeModal").onclick=closeModal;root.querySelector(".modal-backdrop").addEventListener("click",e=>{if(e.target.classList.contains("modal-backdrop"))closeModal()})}
 function closeModal(){root.innerHTML=""}
 function authHeaders(){return !!localStorage.getItem("tixora_customer_token")}
 function saveSession(data){
   if(!data || !data.accessToken || !data.role || !data.email) throw new Error("The server returned an incomplete sign-in response.");
   localStorage.setItem("tixora_customer_token",data.accessToken);
   localStorage.setItem("tixora_customer_user",JSON.stringify(data));
   me=data; updateAccount();
 }
 function clearSession(){localStorage.removeItem("tixora_customer_token");localStorage.removeItem("tixora_customer_user");me=null;updateAccount()}
 function updateAccount(){
   if(me && authHeaders()){
     $("#loginBtn").classList.add("hidden");$("#accountBtn").classList.remove("hidden");
     $("#accountBtn").textContent=(me.fullName||me.email||"U").trim().slice(0,1).toUpperCase();
     $("#accountBtn").title=me.fullName||me.email;
   } else {$("#loginBtn").classList.remove("hidden");$("#accountBtn").classList.add("hidden")}
 }
 function authModal(mode="login"){
   const register=mode==="register";
   const title=register?"Create your Tixora account":"Welcome back";
   modal(title,`
     <div class="auth-tabs">
       <button type="button" class="auth-tab ${!register?"active":""}" data-auth-tab="login">Sign in</button>
       <button type="button" class="auth-tab ${register?"active":""}" data-auth-tab="register">Create account</button>
     </div>
     <form id="authForm" novalidate>
       ${register?`<div class="field"><label for="authName">Full name</label><input id="authName" name="fullName" autocomplete="name" maxlength="100" required placeholder="Your full name"></div>`:""}
       <div class="field"><label for="authEmail">Email address</label><input id="authEmail" name="email" type="email" autocomplete="email" maxlength="254" required placeholder="you@example.com"></div>
       <div class="field"><label for="authPassword">Password</label><div class="password-wrap"><input id="authPassword" name="password" type="password" autocomplete="${register?"new-password":"current-password"}" minlength="${register?8:1}" maxlength="72" required placeholder="${register?"At least 8 characters":"Enter your password"}"><button type="button" class="password-toggle" id="togglePassword" aria-label="Show password">Show</button></div>${register?'<small class="muted">Use 8–72 characters.</small>':""}</div>
       <p class="auth-error hidden" id="authError" role="alert"></p>
       <button class="btn btn-primary auth-submit" id="authSubmit" type="submit">${register?"Create account":"Sign in"}</button>
     </form>
     <p class="auth-foot muted">${register?"Already registered?":"New to Tixora?"} <a href="#" id="switchAuth">${register?"Sign in":"Create an account"}</a></p>
   `);
   document.querySelectorAll("[data-auth-tab]").forEach(b=>b.onclick=()=>authModal(b.dataset.authTab));
   $("#switchAuth").onclick=e=>{e.preventDefault();authModal(register?"login":"register")};
   $("#togglePassword").onclick=()=>{let input=$("#authPassword");let show=input.type==="password";input.type=show?"text":"password";$("#togglePassword").textContent=show?"Hide":"Show";$("#togglePassword").setAttribute("aria-label",show?"Hide password":"Show password")};
   $("#authForm").onsubmit=async e=>{
     e.preventDefault();
     const form=e.currentTarget;
     const email=form.elements.email.value.trim().toLowerCase();
     const password=form.elements.password.value;
     const fullName=register?form.elements.fullName.value.trim():undefined;
     const errorBox=$("#authError"),submit=$("#authSubmit");
     errorBox.classList.add("hidden");errorBox.textContent="";
     if(!email || !form.elements.email.checkValidity()){errorBox.textContent="Enter a valid email address.";errorBox.classList.remove("hidden");return}
     if(register && (!fullName || fullName.length>100)){errorBox.textContent="Enter your name (maximum 100 characters).";errorBox.classList.remove("hidden");return}
     if(register && (password.length<8 || password.length>72)){errorBox.textContent="Password must contain between 8 and 72 characters.";errorBox.classList.remove("hidden");return}
     if(!register && (!password || password.length>72)){errorBox.textContent="Enter your password.";errorBox.classList.remove("hidden");return}
     submit.disabled=true;submit.textContent=register?"Creating account…":"Signing in…";
     try{
       // Match the backend records exactly. Login does not send a fullName property.
       const data=register
         ? await API.register({fullName,email,password})
         : await API.login({email,password});
       saveSession(data);
       closeModal();
       toast(register?"Your account has been created.":"You are now signed in.");
     }catch(err){
       errorBox.textContent=err.message||"Authentication failed. Please try again.";
       errorBox.classList.remove("hidden");
     }finally{
       if($("#authSubmit")){submit.disabled=false;submit.textContent=register?"Create account":"Sign in"}
     }
   };
 }
 async function loadMovies(){try{movies=await API.get("/api/movies");populateFilters();renderMovies();loadCities()}catch(e){$("#movieGrid").innerHTML=`<div class="empty">Unable to load movies. Check that the backend is running at ${esc(API.base)} and CORS allows this frontend.<br><small>${esc(e.message)}</small></div>`}}
 async function loadCities(){
   try{
     const groups=await Promise.all(movies.map(m=>API.get(`/api/shows/movie/${m.id}`).catch(()=>[])));
     showsByMovie=new Map(movies.map((m,i)=>[m.id,(groups[i]||[]).filter(show=>show.active===true&&new Date(show.startAt)>new Date())]));
     const cities=[...new Set([...showsByMovie.values()].flat().map(show=>show.city).filter(Boolean))].sort();
     $("#citySelect").innerHTML='<option value="">All cities</option>'+cities.map(c=>`<option value="${esc(c)}">${esc(c)}</option>`).join("");
     $("#citySelect").value=selectedCity;
     renderMovies();
   }catch(error){console.error("Unable to load show availability",error)}
 }
 function populateFilters(){let cities=[...new Set([])];let genres=[...new Set(movies.map(m=>m.genre).filter(Boolean))];$("#genreFilter").innerHTML='<option value="">All genres</option>'+genres.map(g=>`<option>${esc(g)}</option>`).join("");}
 function renderMovies(){let q=$("#movieSearch").value.toLowerCase(),g=$("#genreFilter").value;let list=movies.filter(m=>{const available=showsByMovie.get(m.id)||[];const cityMatch=!selectedCity||available.some(show=>(show.city||"").toLowerCase()===selectedCity.toLowerCase());return available.length>0&&cityMatch&&(m.title||"").toLowerCase().includes(q)&&(!g||m.genre===g)});$("#movieGrid").innerHTML=list.length?list.map((m,i)=>`<article class="movie-card"><div class="poster" style="background:${posterGradient(i)}"><span class="poster-number">TIXORA ORIGINAL</span><span class="poster-letters">${esc(m.title)}</span></div><div class="movie-info"><h3>${esc(m.title)}</h3><div class="movie-meta"><span>${esc(m.genre||"Movie")}</span><span>•</span><span>${esc(m.language||"")}</span><span>•</span><span>${m.durationMinutes||"—"} min</span></div><div class="movie-bottom"><span class="rating">★ ${Number(m.rating||0).toFixed(1)} / 10</span><button class="btn btn-primary btn-small" data-book="${m.id}">Book tickets ↗</button></div></div></article>`).join(""):'<div class="empty">No movies match your search right now.</div>';document.querySelectorAll("[data-book]").forEach(b=>b.onclick=()=>openMovie(Number(b.dataset.book)))}
 function posterGradient(i){return ["linear-gradient(145deg,#38465e,#1a2031)","linear-gradient(145deg,#65454c,#231b2c)","linear-gradient(145deg,#425c55,#172c2a)","linear-gradient(145deg,#63553e,#27202a)","linear-gradient(145deg,#4b426f,#1e2036)"][i%5]}
 async function openMovie(id){selectedMovie=movies.find(m=>m.id===id);try{shows=await API.get(`/api/shows/movie/${id}`);shows=shows.filter(s=>s.active!==false&&new Date(s.startAt)>new Date());if(selectedCity)shows=shows.filter(s=>(s.city||"").toLowerCase()===selectedCity.toLowerCase());renderShowModal()}catch(e){toast(e.message,true)}}
 function renderShowModal(){let grouped={};shows.forEach(s=>(grouped[s.city||"Other"]??=[]).push(s));modal(selectedMovie.title,`<p class="muted">${esc(selectedMovie.genre)} · ${selectedMovie.durationMinutes} min · ${esc(selectedMovie.language)}</p><div class="list-stack">${Object.entries(grouped).map(([city,arr])=>`<div><div class="eyebrow">${esc(city)}</div>${arr.map(s=>`<button class="booking-card show-choice" data-show="${s.id}" style="width:100%;text-align:left;color:inherit;margin-bottom:8px"><div class="booking-top"><strong>${esc(s.theatreName)} · ${esc(s.screenName)}</strong><span class="pill success">${money(s.ticketPrice)}</span></div><p>${date(s.startAt)} · ${time(s.startAt)} – ${time(s.endAt)}</p></button>`).join("")}</div>`).join("")||'<div class="empty">No upcoming shows are available for this movie.</div>'}</div>`);document.querySelectorAll("[data-show]").forEach(b=>b.onclick=()=>openSeats(Number(b.dataset.show)))}
 async function openSeats(showId){selectedShow=shows.find(s=>s.id===showId);try{seats=await API.get(`/api/bookings/shows/${showId}/seats`);chosen.clear();renderSeatModal()}catch(e){toast(e.message,true)}}
 function renderSeatModal(){let rows={};seats.forEach(s=>(rows[s.rowLabel]??=[]).push(s));let rowsHtml=Object.entries(rows).map(([r,arr])=>`<div class="seat-row"><span class="row-label">${esc(r)}</span>${arr.map(s=>`<button class="seat ${!s.available?"unavailable":chosen.has(s.seatId)?"selected":"available"}" data-seat="${s.seatId}" ${!s.available?"disabled":""} title="${esc(s.seatLabel)} · ${esc(s.category)}">${s.seatNumber}</button>`).join("")}</div>`).join("");let subtotal=chosen.size*Number(selectedShow.ticketPrice||0);modal("Choose your seats",`<p class="muted">${esc(selectedShow.movieTitle)} · ${esc(selectedShow.theatreName)} · ${date(selectedShow.startAt)} at ${time(selectedShow.startAt)}</p><div class="screen-label">SCREEN THIS WAY</div><div class="seat-layout">${rowsHtml}</div><div class="seat-legend"><span><i class="legend-dot"></i> Available</span><span><i class="legend-dot sel"></i> Selected</span><span><i class="legend-dot booked"></i> Unavailable</span></div><p class="muted" style="font-size:11px;text-align:center;margin-top:18px">Select up to 10 seats. Final fees and taxes are calculated by Tixora at booking.</p><div class="summary-line"><span>Selected seats</span><strong id="selectedLabels">${chosen.size?chosen.size:"None"}</strong></div><div class="summary-line total"><span>Ticket subtotal (estimate)</span><strong id="seatSubtotal">${money(subtotal)}</strong></div><div class="modal-actions"><button class="btn btn-ghost" id="backShows">Back</button><button class="btn btn-primary" id="continueBooking" ${chosen.size?"":"disabled"}>Continue to booking</button></div>`,true);document.querySelectorAll("[data-seat]").forEach(b=>b.onclick=()=>{let id=Number(b.dataset.seat);chosen.has(id)?chosen.delete(id):chosen.size<10?chosen.add(id):toast("Maximum 10 seats per booking.");renderSeatModal()});$("#backShows").onclick=renderShowModal;$("#continueBooking").onclick=createBooking}
 async function createBooking(){if(!authHeaders()){closeModal();authModal();toast("Please sign in to book seats.");return}try{let booking=await API.post("/api/bookings",{showId:selectedShow.id,seatIds:[...chosen]});await paymentFlow(booking)}catch(e){toast(e.message,true)}}
 async function paymentFlow(booking){modal("Review your booking",`<p class="muted">Your seats are reserved for a limited time. Complete payment to confirm.</p><div class="booking-card"><h3>${esc(booking.movieTitle)}</h3><p>${esc(booking.theatreName)} · ${esc(booking.screenName)}<br>${date(booking.showStartAt)} · ${time(booking.showStartAt)}<br>Seats: ${esc((booking.seats||[]).join(", "))}</p><div class="summary-line"><span>Tickets</span><strong>${money(booking.ticketSubtotal)}</strong></div><div class="summary-line"><span>Convenience fee</span><strong>${money(booking.convenienceFeeAmount)}</strong></div><div class="summary-line"><span>GST</span><strong>${money(booking.gstAmount)}</strong></div><div class="summary-line total"><span>Total payable</span><strong>${money(booking.totalAmount)}</strong></div><small class="muted">Booking reference: ${esc(booking.bookingReference)}</small></div><div class="modal-actions"><button class="btn btn-ghost" id="cancelReview">Close</button><button class="btn btn-primary" id="payNow">Pay ${money(booking.totalAmount)} ↗</button></div>`);$("#cancelReview").onclick=closeModal;$("#payNow").onclick=()=>startRazorpay(booking)}
 async function startRazorpay(booking){try{let order=await API.post("/api/payments/create-order",{bookingReference:booking.bookingReference});if(!window.Razorpay)throw new Error("Razorpay Checkout did not load. Check your internet connection.");let options={key:order.razorpayKeyId,amount:Math.round(Number(order.amount)*100),currency:order.currency||"INR",name:"Tixora",description:`Movie booking ${booking.bookingReference}`,order_id:order.razorpayOrderId,prefill:{name:order.customerName||me?.fullName,email:order.customerEmail||me?.email},theme:{color:"#ffcf70"},handler:async response=>{try{let verified=await API.post("/api/payments/verify",{razorpayOrderId:response.razorpay_order_id,razorpayPaymentId:response.razorpay_payment_id,razorpaySignature:response.razorpay_signature});modal("Booking confirmed",`<div class="empty"><div style="font-size:40px;color:var(--green)">✓</div><h3>${esc(verified.message||"Payment verified successfully")}</h3><p>Booking reference: <strong>${esc(verified.bookingReference)}</strong></p><p>Payment status: ${esc(verified.paymentStatus)}</p></div><div class="modal-actions"><button class="btn btn-primary" id="done">Done</button></div>`);$("#done").onclick=()=>{closeModal();loadMovies()}}catch(e){toast("Payment received but verification needs attention: "+e.message,true)}},modal: {ondismiss:()=>toast("Payment window closed. Your booking may expire if payment is not completed.")}};let rz=new Razorpay(options);rz.on("payment.failed",async r=>{try{let failedPaymentId=r.error.metadata?.payment_id;if(failedPaymentId)await API.post("/api/payments/failure",{razorpayOrderId:r.error.metadata?.order_id||order.razorpayOrderId,razorpayPaymentId:failedPaymentId})}catch{}toast(r.error.description||"Payment failed",true)});rz.open()}catch(e){toast(e.message,true)}}
 function accountMenu(){
   modal("Your account",`<div class="booking-card"><h3>${esc(me?.fullName||"Tixora member")}</h3><p>${esc(me?.email||"")}</p><span class="pill success">${esc(me?.role||"CUSTOMER")}</span></div><div class="modal-actions" style="justify-content:space-between"><button class="btn btn-ghost" id="signOut">Sign out</button><button class="btn btn-primary" id="openBookings">My bookings</button></div>`);
   $("#signOut").onclick=()=>{clearSession();closeModal();toast("You have signed out.")};
   $("#openBookings").onclick=loadMyBookings;
 }
 async function loadMyBookings(){if(!authHeaders()){authModal();return}try{let list=await API.get("/api/bookings/my");modal("My bookings",`<div class="list-stack">${list.map(b=>`<article class="booking-card"><div class="booking-top"><div><h3>${esc(b.movieTitle)}</h3><small class="muted">${esc(b.bookingReference)}</small></div><span class="pill ${b.status==="CONFIRMED"?"success":b.status==="CANCELLED"?"danger":"warn"}">${esc(b.status)}</span></div><p>${esc(b.theatreName)} · ${esc(b.screenName)}<br>${date(b.showStartAt)} · ${time(b.showStartAt)}<br>Seats: ${esc((b.seats||[]).join(", "))}</p><div class="summary-line"><span>Total</span><strong>${money(b.totalAmount)}</strong></div><div class="booking-actions"><button class="btn btn-ghost btn-small" data-detail="${esc(b.bookingReference)}">Details</button>${b.status==="CONFIRMED"?`<button class="btn btn-danger btn-small" data-cancel="${esc(b.bookingReference)}">Cancel booking</button>`:""}</div></article>`).join("")||'<div class="empty">You have no bookings yet.</div>'}</div>`,true);document.querySelectorAll("[data-cancel]").forEach(b=>b.onclick=()=>cancelBooking(b.dataset.cancel));document.querySelectorAll("[data-detail]").forEach(b=>b.onclick=()=>bookingDetails(b.dataset.detail))}catch(e){toast(e.message,true)}}
 async function bookingDetails(ref){try{let b=await API.get(`/api/bookings/${encodeURIComponent(ref)}`);modal("Booking details",`<div class="detail-grid">${Object.entries({"Reference":b.bookingReference,"Movie":b.movieTitle,"Theatre":b.theatreName,"Screen":b.screenName,"Show":date(b.showStartAt)+" · "+time(b.showStartAt),"Seats":(b.seats||[]).join(", "),"Booking status":b.status,"Payment status":b.paymentStatus,"Ticket subtotal":money(b.ticketSubtotal),"Convenience fee":money(b.convenienceFeeAmount),"GST":money(b.gstAmount),"Total":money(b.totalAmount)}).map(([k,v])=>`<div class="detail-box"><small>${k}</small><strong>${esc(v??"—")}</strong></div>`).join("")}</div>`)}catch(e){toast(e.message,true)}}
 async function cancelBooking(ref){if(!confirm("Cancel this booking? The cancellation charge and refund are calculated using the policy saved with this booking."))return;try{let r=await API.post(`/api/bookings/${encodeURIComponent(ref)}/cancel`,{});modal("Cancellation result",`<div class="booking-card"><h3>${esc(r.message||"Cancellation processed")}</h3><div class="summary-line"><span>Booking</span><strong>${esc(r.bookingReference)}</strong></div><div class="summary-line"><span>Cancellation charge (${r.cancellationChargePercentage}%)</span><strong>${money(r.cancellationChargeAmount)}</strong></div><div class="summary-line total"><span>Refund amount</span><strong>${money(r.refundAmount)}</strong></div><p class="muted">Payment status: ${esc(r.paymentStatus)}</p></div><div class="modal-actions"><button class="btn btn-primary" id="backBookings">Close</button></div>`);$("#backBookings").onclick=loadMyBookings}catch(e){toast(e.message,true)}}
 $("#loginBtn").onclick=()=>authModal();$("#accountBtn").onclick=()=>accountMenu();$("#myBookingsBtn").onclick=loadMyBookings;$("#movieSearch").oninput=renderMovies;$("#genreFilter").onchange=renderMovies;$("#citySelect").onchange=()=>{selectedCity=$("#citySelect").value;renderMovies();};$("#menuToggle").onclick=()=>$(".main-nav").classList.toggle("open");$("#year").textContent=new Date().getFullYear();updateAccount();loadMovies();
})();