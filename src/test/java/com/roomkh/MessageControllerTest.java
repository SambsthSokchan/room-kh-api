package com.roomkh;

import com.roomkh.controller.MessageController;
import com.roomkh.dto.request.MessageRequestDTO;
import com.roomkh.dto.response.MessageResponseDTO;
import com.roomkh.entity.LandlordProfile;
import com.roomkh.entity.Room;
import com.roomkh.entity.User;
import com.roomkh.enums.UserRole;
import com.roomkh.exception.ForbiddenException;
import com.roomkh.repository.DirectMessageRepository;
import com.roomkh.repository.RoomRepository;
import com.roomkh.repository.UserRepository;
import com.roomkh.security.CustomUserDetails;
import com.roomkh.service.MessageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.Invocation;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MessageControllerTest {
    private MessageService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        service = mock(MessageService.class);
        mvc = MockMvcBuilders.standaloneSetup(new MessageController(service))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
        CustomUserDetails principal = new CustomUserDetails(User.builder().userId(42L).role(UserRole.RENTER).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void roomMessagesBindRoomRenterAndAuthenticatedUser() throws Exception {
        when(service.getRoomMessages(7L, 42L, 19L)).thenReturn(List.of(
                new MessageResponseDTO(1L, 7L, 19L, 42L, "Sender", "Hello", null)));
        mvc.perform(get("/api/messages/room/7").param("renterId", "19"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].content").value("Hello"))
                .andExpect(jsonPath("$.data[0].roomId").value(7));

        assertArrayEquals(new Object[]{7L, 42L, 19L}, onlyInvocation("getRoomMessages").getArguments());
    }

    @Test
    void roomMessagesAllowMissingRenter() throws Exception {
        mvc.perform(get("/api/messages/room/7")).andExpect(status().isOk());

        assertArrayEquals(new Object[]{7L, 42L, null}, onlyInvocation("getRoomMessages").getArguments());
    }

    @Test
    void invalidRenterIdIsRejectedBeforeServiceCall() throws Exception {
        mvc.perform(get("/api/messages/room/7").param("renterId", "invalid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void sendBindsBodyAndAuthenticatedUser() throws Exception {
        when(service.sendMessage(eq(42L), any(MessageRequestDTO.class)))
                .thenReturn(new MessageResponseDTO(1L, 7L, 19L, 42L, "Sender", "Hello", null));
        mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":7,\"renterId\":19,\"content\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("Hello"));

        Object[] arguments = onlyInvocation("sendMessage").getArguments();
        assertEquals(42L, arguments[0]);
        assertRequest(arguments[1], 7L, 19L, "Hello");
    }

    @Test
    void sendAllowsMissingRenter() throws Exception {
        mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":7,\"content\":\"Hello\"}"))
                .andExpect(status().is2xxSuccessful());

        Object[] arguments = onlyInvocation("sendMessage").getArguments();
        assertEquals(42L, arguments[0]);
        assertRequest(arguments[1], 7L, null, "Hello");
    }

    @Test
    void sendRejectsMissingRoomAndBlankContent() throws Exception {
        for (String body : List.of("{\"content\":\"Hello\"}", "{\"roomId\":7,\"content\":\"   \"}")) {
            mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void conversationsUseAuthenticatedUser() throws Exception {
        mvc.perform(get("/api/messages/conversations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        assertArrayEquals(new Object[]{42L}, onlyInvocation("getConversations").getArguments());
    }

    @Test
    void serviceRejectsAccessToAnotherRentersConversation() {
        DirectMessageRepository messages = mock(DirectMessageRepository.class);
        RoomRepository rooms = mock(RoomRepository.class);
        UserRepository users = mock(UserRepository.class);
        MessageService realService = new MessageService(messages, rooms, users);
        User landlord = User.builder().userId(10L).build();
        Room room = Room.builder().roomId(7L)
                .landlord(LandlordProfile.builder().user(landlord).build()).build();
        when(rooms.findById(7L)).thenReturn(Optional.of(room));

        assertThrows(ForbiddenException.class, () -> realService.getRoomMessages(7L, 42L, 19L));
        verifyNoInteractions(messages, users);
    }

    private Invocation onlyInvocation(String method) {
        List<Invocation> invocations = List.copyOf(mockingDetails(service).getInvocations());
        assertEquals(1, invocations.size());
        assertEquals(method, invocations.getFirst().getMethod().getName());
        return invocations.getFirst();
    }

    private void assertRequest(Object request, Long roomId, Long renterId, String content) throws Exception {
        assertEquals("com.roomkh.dto.request.MessageRequestDTO", request.getClass().getName());
        assertEquals(roomId, request.getClass().getMethod("getRoomId").invoke(request));
        assertEquals(renterId, request.getClass().getMethod("getRenterId").invoke(request));
        assertEquals(content, request.getClass().getMethod("getContent").invoke(request));
    }
}