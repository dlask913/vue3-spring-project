package com.example.noticeboardservice.service.member;

import com.example.noticeboardservice.dto.file.FileInfoRequestDto;
import com.example.noticeboardservice.dto.file.FileType;
import com.example.noticeboardservice.dto.member.*;
import com.example.noticeboardservice.exception.member.InvalidAddressException;
import com.example.noticeboardservice.exception.member.MemberDuplicateException;
import com.example.noticeboardservice.exception.member.MemberNotFoundException;
import com.example.noticeboardservice.exception.member.PasswordMismatchException;
import com.example.noticeboardservice.mapper.member.MemberMapper;
import com.example.noticeboardservice.service.file.FileInfoService;
import com.example.noticeboardservice.utils.JwtTokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {
    private final MemberMapper memberMapper;
    private final JwtTokenUtil jwtTokenUtil;
    private final FileInfoService fileInfoServiceImpl;
    private final AddressService addressServiceImpl;
    @Value("${member-img-location}")
    private String memberImgLocation;

    @Override
    public LoginResponseDto login(LoginRequestDto loginRequestDto) {
        MemberResponseDto memberResponseDto = findMemberByEmail(loginRequestDto.getEmail())
                .orElseThrow(MemberNotFoundException::new);

        if (!(memberResponseDto.email().equals(loginRequestDto.getEmail())
                && memberResponseDto.password().equals(loginRequestDto.getPassword()))) {
            throw new PasswordMismatchException();
        }

        String accessToken = jwtTokenUtil.generateToken(memberResponseDto.email());
        String refreshToken = jwtTokenUtil.generateRefreshToken(memberResponseDto.email());

        return LoginResponseDto.builder()
                .memberId(memberResponseDto.id())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    @Override
    public int registerMember(MemberRequestDto memberRequestDto) {
        if(findMemberByEmail(memberRequestDto.getEmail()).isPresent()){ // 이메일 중복 체크
            throw new MemberDuplicateException();
        }

        AddressRequestDto address = memberRequestDto.getAddress();
        boolean hasAddress = hasAddress(address);
        if (hasAddress) {
            validateAddressCoordinates(address);
        }

        int memberResult = memberMapper.insertMember(memberRequestDto);
        if (memberResult <= 0 || !hasAddress) {
            return memberResult;
        }

        address.saveMemberId(memberRequestDto.getId());
        int addressResult = addressServiceImpl.insertAddress(address);

        return (memberResult > 0 && addressResult > 0) ? 1 : 0;
    }

    private boolean hasAddress(AddressRequestDto address) {
        return address != null && (StringUtils.hasText(address.getAddressName())
                || StringUtils.hasText(address.getRoadAddressName())
                || address.getLatitude() != null || address.getLongitude() != null);
    }

    private void validateAddressCoordinates(AddressRequestDto address) {
        BigDecimal latitude = address.getLatitude();
        BigDecimal longitude = address.getLongitude();
        if (latitude == null || longitude == null
                || latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0
                || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new InvalidAddressException();
        }
    }
    @Override
    public int updateMember(MemberRequestDto memberRequestDto, MultipartFile memberImg) {
        FileInfoRequestDto fileInfoRequestDto = FileInfoRequestDto.builder()
                .typeId(memberRequestDto.getId())
                .fileType(FileType.MEMBER)
                .build();

        if(memberImg != null){ // 이미지 있을 때만 저장
            fileInfoServiceImpl.findByTypeId(memberRequestDto.getId(), FileType.MEMBER)
                    .ifPresent(file -> fileInfoServiceImpl.deleteFile(
                            file.getId(), memberImgLocation, file.getFileName())); // 기존 이미지 삭제

            fileInfoServiceImpl.saveFile(fileInfoRequestDto, memberImg, memberImgLocation);
        }

        return memberMapper.updateMember(memberRequestDto);
    }

    @Override
    public MemberResponseDto findMember(Long memberId) {
        return Optional.ofNullable(memberMapper.findMember(memberId))
                .orElseThrow(MemberNotFoundException::new);
    }

    @Override
    public Optional<MemberResponseDto> findMemberByEmail(String email) {
        return Optional.ofNullable(memberMapper.findMemberByEmail(email));
    }

    @Override
    public int deleteMember(Long memberId) {
        fileInfoServiceImpl.findByTypeId(memberId, FileType.MEMBER)
                .ifPresent(fileDto -> fileInfoServiceImpl.deleteFile(
                        fileDto.getId(), memberImgLocation, fileDto.getFileName())); // 있으면 삭제

        return memberMapper.deleteMember(memberId);
    }

    @Override
    public List<MemberResponseDto> findAllMembers() {
        return memberMapper.findAllMembers();
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        MemberResponseDto member = findMemberByEmail(email).orElseThrow(MemberNotFoundException::new);
        return new User(
                member.email(), member.password(),
                true, true, true, true,
                new ArrayList<>()
        );
    }
}
